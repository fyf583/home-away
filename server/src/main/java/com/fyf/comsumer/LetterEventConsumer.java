package com.fyf.comsumer;


import cn.hutool.json.JSONUtil;
import com.fyf.config.RabbitLetterConfig;
import com.fyf.config.RabbitLikeConfig;
import com.fyf.entity.Letter;
import com.fyf.entity.LikeEvent;
import com.fyf.enumeration.LetterStatusEnum;
import com.fyf.mapper.BottleMapper;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LetterEventConsumer {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private BottleMapper bottleMapper;

    @RabbitListener(queues = RabbitLetterConfig.LETTER_QUEUE)
    public void consume(Long letterId, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long tag) {
        try {
            log.info("收到信件:{}", letterId);
            String str = String.valueOf(letterId);
            stringRedisTemplate.opsForSet().add("bottle:letter:pool",str);
        } catch (Exception e) {
            log.error("消费信件事件异常", e);
            try {
                channel.basicNack(tag, false, true);
            } catch (Exception ex) {
                log.error("消息NACK失败", ex);
            }
        }
    }

    @RabbitListener(queues = RabbitLetterConfig.DLX_QUEUE)
    public void setExpired(Long letterId, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long tag){
        try{
            log.info("漂流瓶{}过期",letterId);
            Letter letter = new Letter();
            letter.setId(letterId);
            letter.setStatus(LetterStatusEnum.EXPIRED.getCode());
            Integer affectRows = bottleMapper.updateLetter(letter,LetterStatusEnum.SUBMIT.getCode());
            if(affectRows == 0){
                log.warn("更新漂流瓶状态失败：{}", letterId);
            }
        }catch (Exception e){
            log.error("更新漂流瓶状态失败", e);
            try {
                channel.basicNack(tag, false, true);
            } catch (Exception ex) {
                log.error("消息NACK失败", ex);
            }
        }
    }
}