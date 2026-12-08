package com.fyf.service.impl;

import com.fyf.dto.*;
import com.fyf.entity.UserBlacklist;
import com.fyf.enumeration.UserBlacklistEnum;
import com.fyf.exception.LoginException;
import com.fyf.exception.UserException;
import com.fyf.mapper.CalendarMapper;
import com.fyf.mapper.MyMapper;
import com.fyf.mapper.PostMapper;
import com.fyf.mapper.UserMapper;
import com.fyf.service.BlacklistService;
import com.fyf.service.MyService;
import com.fyf.utils.BaseContext;
import com.fyf.vo.BlackListVO;
import com.fyf.vo.CursorPageVO;
import com.fyf.vo.UserVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class MyServiceImpl implements MyService {
    @Autowired
    private MyMapper myMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private PostMapper postMapper;
    @Autowired
    private CalendarMapper calendarMapper;
    @Autowired
    private BlacklistService blacklistService;

    @Override
    public UserVO getUser(Long targetUser) {
        String hashKey = "user:count:" + targetUser;
        UserVO user = userMapper.getUser(targetUser);
        if (user == null) {
            throw new UserException("该用户不存在");
        }
        Object letterCountObj = stringRedisTemplate.opsForHash().get(hashKey,"letterCount");
        Object postCountObj = stringRedisTemplate.opsForHash().get(hashKey,"postCount");
        Object calendarCountObj = stringRedisTemplate.opsForHash().get(hashKey,"calendarCount");
        if(letterCountObj == null || postCountObj == null || calendarCountObj == null){
            CountDTO countDTO = myMapper.getCount(targetUser);
            user.setLetterCount(countDTO.getLetterCount());
            user.setPostCount(countDTO.getPostCount());
            user.setCalendarCount(countDTO.getCalendarCount());
            Map<String, Object> map = new HashMap<>();
            map.put("letterCount", countDTO.getLetterCount().toString());
            map.put("postCount", countDTO.getPostCount().toString());
            map.put("calendarCount", countDTO.getCalendarCount().toString());
            stringRedisTemplate.opsForHash().putAll(hashKey, map);
            stringRedisTemplate.expire(hashKey,1, TimeUnit.DAYS);
        }else {
            Long letterCount = Long.valueOf(letterCountObj.toString());
            Long postCount = Long.valueOf(postCountObj.toString());
            Long calendarCount = Long.valueOf(calendarCountObj.toString());
            user.setLetterCount(letterCount);
            user.setPostCount(postCount);
            user.setCalendarCount(calendarCount);
        }
        return user;
    }

    @Override
    public CursorPageVO<PostConciseDTO> getPosts(PostPageDTO postPageDTO) {
        String cursorValue = postPageDTO.getCursorValue();
        Integer pageSize = postPageDTO.getPageSize();
        Long userId = postPageDTO.getUserId();
        List<PostConciseDTO> posts = postMapper.getUserPosts(postPageDTO.getUserId(),cursorValue,pageSize+1);
        for( PostConciseDTO post : posts ){
            String content = post.getContent();
            String contentSummary = "";
            if (content != null) {
                if(content.length() >= 70){
                    contentSummary = content.substring(0,70)+"…";
                }else{
                    contentSummary = content;
                }
            }
            post.setContent(contentSummary);
        }

        if (userId != null && !posts.isEmpty()) {
            List<Object> pipelineResults = stringRedisTemplate.executePipelined((RedisCallback<Object>) connection -> {
                for (PostConciseDTO post : posts) {
                    connection.sIsMember(("like:post:" + post.getId()).getBytes(), userId.toString().getBytes());
                    connection.get(("like:count:" + post.getId()).getBytes());
                }
                return null;
            });
            int index = 0;
            for (PostConciseDTO post : posts) {
                Boolean isLiked = (Boolean) pipelineResults.get(index++);
                post.setIsLike(Boolean.TRUE.equals(isLiked));
                String likeStr = (String) pipelineResults.get(index++);
                Long likeCount = likeStr == null ? 0L : Long.valueOf(likeStr);
                post.setLikeCount(likeCount);
            }
        } else {
            List<Object> pipelineResults = stringRedisTemplate.executePipelined((RedisCallback<Object>) connection -> {
                for (PostConciseDTO post : posts) {
                    connection.get(("like:count:" + post.getId()).getBytes());
                }
                return null;
            });
            int index = 0;
            for (PostConciseDTO post : posts) {
                String likeStr = (String) pipelineResults.get(index++);
                Long likeCount = likeStr == null ? 0L : Long.valueOf(likeStr);
                post.setIsLike(false);
                post.setLikeCount(likeCount);
            }
        }

        CursorPageVO<PostConciseDTO> vo = new CursorPageVO<>();
        boolean hasMore;
        Object nextCursor = null;
        if(posts.size() > pageSize){
            hasMore = true;
            posts.remove(posts.size() -1);
            nextCursor = posts.get(posts.size()-1).getCreateTime();
        }else{
            hasMore = false;
            nextCursor = null;
        }
        vo.setList(posts);
        vo.setHasMore(hasMore);
        vo.setNextCursor(nextCursor);
        return vo;
    }

    @Override
    public Boolean isBlack(Long targetUser) {
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            return false;
        }
        if (userId.equals(targetUser)) {
            return false;
        }
        return blacklistService.isBlack(userId, targetUser);
    }

    @Override
    public CursorPageVO<CalendarDTO> getCalendars(CalendarPageDTO calendarPageDTO) {
        String cursorValue = calendarPageDTO.getCursorValue();
        Integer pageSize = calendarPageDTO.getPageSize();
        List<CalendarDTO> list = calendarMapper.getUserCalendars(calendarPageDTO.getUserId(),cursorValue,pageSize+1);

        CursorPageVO<CalendarDTO> vo = new CursorPageVO<>();
        boolean hasMore;
        Object nextCursor = null;
        if(list.size() > pageSize){
            hasMore = true;
            list.remove(list.size() -1);
            nextCursor = list.get(list.size()-1).getCreateTime();
        }else{
            hasMore = false;
            nextCursor = null;
        }
        vo.setList(list);
        vo.setHasMore(hasMore);
        vo.setNextCursor(nextCursor);
        return vo;
    }

    @Override
    public CursorPageVO<BlackListVO> getBlackList(BlackListPageDTO blackListPageDTO) {
        Integer pageSize = blackListPageDTO.getPageSize();
        if (pageSize == null || pageSize <= 0) {
            pageSize = 12;
        }
        if (pageSize > 50) {
            pageSize = 50;
        }
        String cursorValue = blackListPageDTO.getCursorValue();
        Long cursorValueId = blackListPageDTO.getCursorValueId();
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new LoginException("请先登录");
        }
        List<BlackListVO> list = userMapper.getBlackList(userId, UserBlacklistEnum.BLACK.getCode(),pageSize+1,cursorValue,cursorValueId);

        CursorPageVO<BlackListVO> vo = new CursorPageVO<>();
        boolean hasMore;
        Object nextCursor;
        Long nextCursorId;
        if(list.size() > pageSize){
            hasMore = true;
            list.remove(list.size() -1);
            nextCursor = list.get(list.size()-1).getCreateTime();
            nextCursorId = list.get(list.size()-1).getId();
        }else{
            hasMore = false;
            nextCursor = null;
            nextCursorId = null;
        }

        vo.setList(list);
        vo.setHasMore(hasMore);
        vo.setNextCursor(nextCursor);
        vo.setNextCursorId(nextCursorId);

        return vo;
    }

    @Override
    public void cancelBlack(Long id) {
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new LoginException("请先登录");
        }

        UserBlacklist black = userMapper.getBlackById(id);
        if (black == null) {
            throw new UserException("拉黑记录不存在");
        }
        if (!userId.equals(black.getUserId())) {
            throw new UserException("报错了，请重试");
        }
        if (UserBlacklistEnum.UNLOCK.getCode().equals(black.getStatus())) {
            throw new UserException("该用户尚未被拉黑");
        }
        UserBlacklist userBlacklist = new UserBlacklist();
        userBlacklist.setUserId(userId);
        userBlacklist.setUserBlack(black.getUserBlack());
        userBlacklist.setStatus(UserBlacklistEnum.UNLOCK.getCode());
        userMapper.insertblack(userBlacklist);

        blacklistService.removeBlack(userId, black.getUserBlack());
    }
}
