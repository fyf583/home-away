package com.fyf.Task;

import com.fyf.enumeration.LetterStatusEnum;
import com.fyf.mapper.BottleMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class LetterExpiredScanTask {
    @Autowired
    private BottleMapper bottleMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Scheduled(fixedRate = 24 * 60 * 60 * 1000)
    public void scan() {
        log.info("【漂流瓶过期兜底定时任务开始执行】");
        int pageSize = 200;
        List<Long> letterIdList;
        do {
            // 批量查询：状态是待投递、创建时间超过7天的瓶子
            letterIdList = bottleMapper.selectExpiredLetterBatch(LetterStatusEnum.SUBMIT.getCode(), pageSize);
            if (letterIdList == null || letterIdList.isEmpty()) {
                break;
            }
            for (Long letterId : letterIdList) {
                // 条件更新：只有状态为SUBMIT才修改为过期
                int rows = bottleMapper.setLetterExpiredById(letterId,LetterStatusEnum.EXPIRED.getCode(), LetterStatusEnum.SUBMIT.getCode());
                if (rows > 0) {
                    log.info("兜底任务标记瓶子过期，id:{}", letterId);
                    // 可选：从Redis瓶子池移除这个过期瓶子
                    stringRedisTemplate.opsForSet().remove("bottle:letter:pool", String.valueOf(letterId));
                }
            }
        } while (letterIdList.size() >= pageSize);
        log.info("【漂流瓶过期兜底定时任务执行结束】");
    }
}
