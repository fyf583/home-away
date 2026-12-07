package com.fyf.Task;

import cn.hutool.json.JSONUtil;
import com.fyf.entity.LikeEvent;
import com.fyf.mapper.PostMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

//@Slf4j
//@Component
//public class LikeSyncTask {
//    @Autowired
//    private StringRedisTemplate stringRedisTemplate;
//    @Autowired
//    private PostMapper postMapper;
//
//    private static final String LIKE_DB_BUFFER_KEY = "like:db:buffer";
//
//    @Scheduled(fixedRate = 5 * 60 * 1000)
//    public void syncLikeToDb() {
//        log.info("开始同步点赞数据到DB");
//        List<String> jsonList = stringRedisTemplate.opsForList().range(LIKE_DB_BUFFER_KEY, 0, -1);
//        if (CollectionUtils.isEmpty(jsonList)) {
//            log.info("暂无点赞事件，跳过同步");
//            return;
//        }
//        stringRedisTemplate.delete(LIKE_DB_BUFFER_KEY);
//
//        List<LikeEvent> eventList = jsonList.stream()
//                .map(json -> JSONUtil.toBean(json, LikeEvent.class))
//                .collect(Collectors.toList());
//
//        Map<Long, Integer> postDeltaMap = new HashMap<>();
//        List<LikeEvent> addEvents = new ArrayList<>();
//        List<LikeEvent> delEvents = new ArrayList<>();
//
//        for (LikeEvent event : eventList) {
//            int delta = event.getOperateType() == 1 ? 1 : -1;
//            postDeltaMap.put(event.getPostId(), postDeltaMap.getOrDefault(event.getPostId(), 0) + delta);
//            if(event.getOperateType() ==1){
//                event.setCreateTime(LocalDateTime.now());
//                addEvents.add(event);
//            }else{
//                event.setCreateTime(LocalDateTime.now());
//                delEvents.add(event);
//            }
//        }
//
//        for (Map.Entry<Long, Integer> entry : postDeltaMap.entrySet()) {
//            postMapper.setLikeCount(entry.getKey(), entry.getValue());
//        }
//        if(!addEvents.isEmpty()){
//            postMapper.batchInsertLike(addEvents);
//        }
//        if(!delEvents.isEmpty()){
//            postMapper.batchDeleteLike(delEvents);
//        }
//        log.info("点赞同步完成，处理事件数量：{}", eventList.size());
//    }
//}