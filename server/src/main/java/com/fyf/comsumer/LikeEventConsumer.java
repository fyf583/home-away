package com.fyf.comsumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fyf.config.RabbitLikeConfig;
import com.fyf.entity.LikeEvent;
import com.fyf.entity.LikePost;
import com.fyf.mapper.PostMapper;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
public class LikeEventConsumer {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private PostMapper postMapper;

    private static final String LIKE_POST_REDIS_KEY_PREFIX = "like:post:";

    @RabbitListener(queues = RabbitLikeConfig.LIKE_QUEUE,containerFactory = "batchContainerFactory")
    public void batchConsume(List<Message> messages, Channel channel) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.registerModule(new JavaTimeModule());
            objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
            List<LikeEvent> eventList = messages.stream()
                    .map(msg -> {
                        try {
                            return objectMapper.readValue(msg.getBody(), LikeEvent.class);
                        } catch (IOException e) {
                            throw new RuntimeException("反序列化失败", e);
                        }
                    })
                    .collect(Collectors.toList());

            log.info("批量收到点赞事件，数量:{}", eventList.size());
            Map<String,LikeEvent> mergeMap = new HashMap<>();
            for (LikeEvent event : eventList) {
                String key = event.getUserId() + ":" + event.getPostId();
                mergeMap.put(key,event);
            }
            List<LikeEvent> mergedList = new ArrayList<>(mergeMap.values());

            Map<String,Boolean> batchCache = new HashMap<>();
            for(LikeEvent event : mergedList){
                Long userId = event.getUserId();
                Long postId = event.getPostId();
                String cacheKey = userId + ":" + postId;

                Boolean realLiked;
                LikePost dbRecord = null;
                if(batchCache.containsKey(cacheKey)){
                    realLiked = batchCache.get(cacheKey);
                }else{
                    String redisKey = LIKE_POST_REDIS_KEY_PREFIX + postId;
                    try {
                        realLiked = stringRedisTemplate.opsForSet().isMember(redisKey,userId.toString());
                    }catch (Exception e){
                        log.error("Redis查询点赞状态异常，降级DB查询 userId:{},postId:{}", userId, postId, e);
                        dbRecord = postMapper.selectByUserPost(userId,postId);
                        realLiked = dbRecord != null && dbRecord.getStatus()==1;
                    }
                    batchCache.put(cacheKey,realLiked);
                }
                if (dbRecord == null) {
                    dbRecord = postMapper.selectByUserPost(userId,postId);
                }
                boolean dbLiked = dbRecord != null && dbRecord.getStatus()==1;

                int delta = 0;
                if(Boolean.TRUE.equals(realLiked) && !dbLiked){
                    delta = 1;
                }else if(Boolean.FALSE.equals(realLiked) && dbLiked){
                    delta = -1;
                }
                if(delta == 0){
                    continue;
                }

                if(dbRecord == null){
                    LikePost newRecord = new LikePost();
                    newRecord.setUserId(userId);
                    newRecord.setPostId(postId);
                    newRecord.setStatus(Boolean.TRUE.equals(realLiked) ? 1 : 0);
                    postMapper.insertLike(newRecord);
                }else {
                    dbRecord.setStatus(Boolean.TRUE.equals(realLiked) ? 1 : 0);
                    postMapper.insertLike(dbRecord);
                }
                postMapper.setLikeCount(postId,delta);
            }
            long lastTag = messages.get(messages.size() - 1).getMessageProperties().getDeliveryTag();
            channel.basicAck(lastTag, true);
        } catch (Exception e) {
            log.error("批量消费点赞消息异常", e);
            try {
                long lastTag = messages.get(messages.size() - 1).getMessageProperties().getDeliveryTag();
                channel.basicNack(lastTag, true, true);
            } catch (IOException ex) {
                log.error("NACK失败", ex);
            }
        }
    }
}