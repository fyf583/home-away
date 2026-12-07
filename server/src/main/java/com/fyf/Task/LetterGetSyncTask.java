package com.fyf.Task;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
//
//@Component
//@Slf4j
//public class LetterGetSyncTask {
//
//    @Autowired
//    private StringRedisTemplate stringRedisTemplate;
//
//    private static final String LETTER_DB_BUFFER_KEY = "letter:db:buffer";
//    private static final String BOTTLE_LETTER_POOL = "bottle:letter:pool";
//    private static final int BATCH_SIZE = 100;
//
//    @Scheduled(fixedRate = 2 * 60 * 60 * 1000)
//    public void syncLetter() {
//        log.info("开始同步信件缓冲数据...");
//        long count = 0;
//        while (true) {
//            List<String> idStrList = stringRedisTemplate.opsForList().range(LETTER_DB_BUFFER_KEY, 0, BATCH_SIZE - 1);
//            if (idStrList == null || idStrList.isEmpty()) {
//                break;
//            }
//            stringRedisTemplate.opsForSet().add(BOTTLE_LETTER_POOL, idStrList.toArray(new String[0]));
//            stringRedisTemplate.opsForList().trim(LETTER_DB_BUFFER_KEY, BATCH_SIZE, -1);
//            count += idStrList.size();
//        }
//
//        log.info("同步完成，共更新 {} 个信件", count);
//    }
//}
