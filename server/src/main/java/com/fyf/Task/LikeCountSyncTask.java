package com.fyf.Task;

import com.fyf.dto.PostDTO;
import com.fyf.mapper.PostMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
public class LikeCountSyncTask {

    @Resource
    private PostMapper postMapper;

    /**
     * 每 10 分钟执行一次，同步所有帖子的点赞数
     */
    @Scheduled(fixedRate = 10 * 60 * 1000)
    public void syncAllLikeCount() {
        log.info("开始同步帖子点赞数...");
        List<PostDTO> counts = postMapper.countLikesByPost();
        for (PostDTO dto : counts) {
            postMapper.setLikeCountDirectly(dto.getId(), dto.getLikeCount());
        }
        log.info("同步完成，共更新 {} 个帖子", counts.size());
    }
}
