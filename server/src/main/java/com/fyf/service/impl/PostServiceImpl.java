package com.fyf.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fyf.config.RabbitLikeConfig;
import com.fyf.dto.*;
import com.fyf.entity.*;
import com.fyf.enumeration.*;
import com.fyf.exception.LoginException;
import com.fyf.exception.PostException;
import com.fyf.mapper.CommentMapper;
import com.fyf.mapper.MyMapper;
import com.fyf.mapper.PostMapper;
import com.fyf.mapper.UserMapper;
import com.fyf.service.PostService;
import com.fyf.service.es.EsPostService;
import com.fyf.utils.BaseContext;
import com.fyf.vo.CommentVO;
import com.fyf.vo.CursorPageVO;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.ElasticsearchException;
import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PostServiceImpl implements PostService {
    @Autowired
    private PostMapper postMapper;
    @Autowired
    private CommentMapper commentMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private EsPostService esPostService;

    private final static String BLACK = "black:user:";
    private final static String EMPTY = "EMPTY";
    private final String LIKE_COUNT_KEY_PREFIX = "like:count:";
    private final String LIKE_POST_SET_PREFIX = "like:post:";

    private DefaultRedisScript<Long> likeRedisScript;
    @PostConstruct
    public void initLua() {
        likeRedisScript = new DefaultRedisScript<>();
        likeRedisScript.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/LikeCount.lua")));
        likeRedisScript.setResultType(Long.class);
    }

    @Override
    public CursorPageVO<PostConciseDTO> getPostsList(PostSelectDTO selectDTO) {
        Integer pageSize = selectDTO.getPageSize();
        if (pageSize == null || pageSize <= 0) {
            pageSize = 12;
        }
        if (pageSize > 50) {
            pageSize = 50;
        }
        selectDTO.setPageSize(pageSize);

        PostCursor cursor = null;
        String cursorJsonStr = selectDTO.getCursorValue();
        if (cursorJsonStr != null && !cursorJsonStr.isBlank()) {
            try {
                cursor = objectMapper.readValue(cursorJsonStr, PostCursor.class);
            } catch (Exception e) {
                log.warn("cursor取出异常",e);
                cursor = null;
            }
        }
        if (cursor != null) {
            if (!Objects.equals(cursor.getSortId(), selectDTO.getSortId())
                    || !Objects.equals(cursor.getSequence(), selectDTO.getSequence())) {
                log.warn("游标排序参数与请求参数不一致，重置游标");
                cursor = null;
            }
        }

        SortTypeEnum sortType = SortTypeEnum.getByCode(selectDTO.getSortId());
        String sortColumn = sortType.getDesc();

        SequenceTypeEnum seqEnum = SequenceTypeEnum.getByCode(selectDTO.getSequence());
        String orderDirection = seqEnum.getDesc();

        if (sortType == null) {
            throw new IllegalArgumentException("非法的sortId");
        }
        if (seqEnum == null) {
            throw new IllegalArgumentException("非法的sequence");
        }

        String compareSymbolMain;
        String compareSymbolAux;
        if ("desc".equals(orderDirection)) {
            compareSymbolMain = "<";
            compareSymbolAux = "<";
        } else {
            compareSymbolMain = ">";
            compareSymbolAux = ">";
        }
        String orderSql = sortColumn + " " + orderDirection + ", id " + orderDirection;

        // 处理黑名单
        Long userId = BaseContext.getCurrentId();
        Set<Long> blackAuthorIdSet = new HashSet<>();
        Set<String> blackAuthorIdSetStr = null;
        Boolean redisError = false;
        if (userId != null) {
            // 查Redis是否存用户黑名单
            try {
                blackAuthorIdSetStr = stringRedisTemplate.opsForSet().members(BLACK + userId);
            } catch (RedisConnectionFailureException | RedisSystemException e) {
                log.warn("Redis异常,查询数据库",e);
                redisError = true;
            }

            if (redisError) {
                // Redis挂了
                blackAuthorIdSet = userMapper.queryBlackAuthorByUserId(userId);
            } else if (blackAuthorIdSetStr != null) {
                if (blackAuthorIdSetStr.contains(EMPTY)) {
                    // Redis中无数据（存的是Empty）
                    blackAuthorIdSet = new HashSet<>();
                } else {
                    // 正常黑名单ID集合
                    blackAuthorIdSet = blackAuthorIdSetStr.stream()
                            .map(str -> {
                                try {
                                    return Long.valueOf(str);
                                } catch (NumberFormatException ex) {
                                    log.warn("黑名单存在非法作者ID:{}", str);
                                    return null;
                                }
                            })
                            .filter(Objects::nonNull)
                            .collect(Collectors.toSet());
                }
            } else {
                blackAuthorIdSet = userMapper.queryBlackAuthorByUserId(userId);
                try {
                    if (!blackAuthorIdSet.isEmpty()) {
                        stringRedisTemplate.opsForSet().add(BLACK + userId,
                                blackAuthorIdSet.stream().map(String::valueOf).toArray(String[]::new));
                    } else {
                        stringRedisTemplate.opsForSet().add(BLACK + userId, EMPTY);
                    }
                    stringRedisTemplate.expire(BLACK + userId, 1, TimeUnit.HOURS);
                } catch (Exception ignored) {
                    log.warn("回写黑名单缓存失败",ignored);
                }
            }
        }

            // 查询帖子
        List<PostConciseDTO> posts = postMapper.getPosts(
                selectDTO.getCategoryId(),
                sortColumn,
                compareSymbolMain,
                compareSymbolAux,
                orderSql,
                cursor,
                selectDTO.getPageSize() + 1,
                blackAuthorIdSet,
                PostStatusEnum.PUBLIC.getCode()
        );

        // 帖子内容简洁优化
        for (PostConciseDTO post : posts) {
                String content = post.getContent();
                String contentSummary = "";
                if (content != null) {
                    if (content.length() >= 30) {
                        contentSummary = content.substring(0, 30) + "…";
                    } else {
                        contentSummary = content;
                    }
                }
                post.setContent(contentSummary);
            }

        // 已登录，先查询Redis的点赞和isLiked
        if (userId != null && !posts.isEmpty()) {
            List<Object> pipelineResults = null;
            redisError = false;
            try {
                pipelineResults = stringRedisTemplate.executePipelined((RedisCallback<Object>) connection -> {
                    for (PostConciseDTO post : posts) {
                        // 顺序：sIsMember → get
                        connection.sIsMember((LIKE_POST_SET_PREFIX + post.getId()).getBytes(), userId.toString().getBytes());
                        connection.get((LIKE_COUNT_KEY_PREFIX + post.getId()).getBytes());
                    }
                    return null;
                });
            } catch (RedisSystemException | RedisConnectionFailureException e) {
                log.warn("Redis异常,查询数据库", e);
                redisError = true;
            }

            if (redisError) {
                // Redis挂了，全部查DB，不回填缓存
                List<PostConciseDTO> dbList = postMapper.getIsLikeAndLikeCount(posts,userId);
                Map<Long, PostConciseDTO> dbMap = dbList.stream()
                        .collect(Collectors.toMap(PostConciseDTO::getId, Function.identity()));
                for (PostConciseDTO post : posts) {
                    PostConciseDTO dbDto = dbMap.get(post.getId());
                    if (dbDto != null) {
                        post.setIsLike(dbDto.getIsLike());
                        post.setLikeCount(dbDto.getLikeCount());
                    }
                }
            } else {
                // 收集缓存miss帖子
                List<PostConciseDTO> missPosts = new ArrayList<>();
                Map<Long, Boolean> redisIsLikeMap = new HashMap<>();
                Map<Long, Long> redisCountMap = new HashMap<>();

                int index = 0;
                for (PostConciseDTO post : posts) {
                    Boolean isLike = (Boolean) pipelineResults.get(index++);
                    String countStr = (String) pipelineResults.get(index++);
                    if (countStr == null) {
                        // count key不存在，缓存miss
                        missPosts.add(post);
                    } else {
                        Long likeCount = Long.valueOf(countStr);
                        redisIsLikeMap.put(post.getId(), isLike);
                        redisCountMap.put(post.getId(), likeCount);
                    }
                }

                Map<Long, PostConciseDTO> dbMissMap = new HashMap<>();
                if (!missPosts.isEmpty()) {
                    // 缺失的批量查库
                    List<PostConciseDTO> dbList = postMapper.getIsLikeAndLikeCount(missPosts,userId);
                    dbMissMap = dbList.stream()
                            .collect(Collectors.toMap(PostConciseDTO::getId, Function.identity()));
                    // 回填Redis
                    for (PostConciseDTO dto : dbList) {
                        String countKey = LIKE_COUNT_KEY_PREFIX + dto.getId();
                        try {
                            stringRedisTemplate.opsForValue().set(countKey, dto.getLikeCount().toString(), 7, TimeUnit.DAYS);
                            String setKey = LIKE_POST_SET_PREFIX + dto.getId();
                            if (Boolean.TRUE.equals(dto.getIsLike())) {
                                stringRedisTemplate.opsForSet().add(setKey, userId.toString());
                            }
                            stringRedisTemplate.expire(setKey, 5, TimeUnit.DAYS);
                        } catch (Exception e) {
                            log.warn("帖子点赞缓存回填失败，postId:{}", dto.getId(), e);
                        }
                    }
                }

                // 填充结果
                for (PostConciseDTO post : posts) {
                    if (redisIsLikeMap.containsKey(post.getId())) {
                        post.setIsLike(redisIsLikeMap.get(post.getId()));
                        post.setLikeCount(redisCountMap.get(post.getId()));
                    } else {
                        PostConciseDTO dbDto = dbMissMap.get(post.getId());
                        if (dbDto != null) {
                            post.setIsLike(dbDto.getIsLike());
                            post.setLikeCount(dbDto.getLikeCount());
                        } else {
                            post.setIsLike(false);
                            post.setLikeCount(0L);
                        }
                    }
                }
            }
        }
        // 未登录，只查询点赞数
        else {
            List<Object> pipelineResults = null;
            redisError = false;
            try {
                pipelineResults = stringRedisTemplate.executePipelined((RedisCallback<Object>) connection -> {
                    for (PostConciseDTO post : posts) {
                        connection.get((LIKE_COUNT_KEY_PREFIX + post.getId()).getBytes());
                    }
                    return null;
                });
            } catch (RedisSystemException | RedisConnectionFailureException e) {
                log.warn("Redis异常,查询数据库", e);
                redisError = true;
            }

            if (redisError) {
                // Redis挂了，全部查DB，不回填缓存
                List<PostConciseDTO> dbList = postMapper.getIsLikeAndLikeCount(posts,userId);
                Map<Long, PostConciseDTO> dbMap = dbList.stream()
                        .collect(Collectors.toMap(PostConciseDTO::getId, Function.identity()));
                for (PostConciseDTO post : posts) {
                    PostConciseDTO dbDto = dbMap.get(post.getId());
                    if (dbDto != null) {
                        post.setIsLike(false);
                        post.setLikeCount(dbDto.getLikeCount());
                    }
                }
            } else {
                // 收集缓存miss帖子
                List<PostConciseDTO> missPosts = new ArrayList<>();
                Map<Long, Long> redisCountMap = new HashMap<>();

                int index = 0;
                for (PostConciseDTO post : posts) {
                    String countStr = (String) pipelineResults.get(index++);
                    if (countStr == null) {
                        // count key不存在，缓存miss
                        missPosts.add(post);
                    } else {
                        Long likeCount = Long.valueOf(countStr);
                        redisCountMap.put(post.getId(), likeCount);
                    }
                }

                Map<Long, PostConciseDTO> dbMissMap = new HashMap<>();
                if (!missPosts.isEmpty()) {
                    // 缺失的批量查库
                    List<PostConciseDTO> dbList = postMapper.getIsLikeAndLikeCount(missPosts,userId);
                    dbMissMap = dbList.stream()
                            .collect(Collectors.toMap(PostConciseDTO::getId, Function.identity()));
                    // 回填Redis
                    for (PostConciseDTO dto : dbList) {
                        String countKey = LIKE_COUNT_KEY_PREFIX + dto.getId();
                        try {
                            stringRedisTemplate.opsForValue().set(countKey, dto.getLikeCount().toString(), 7, TimeUnit.DAYS);
                        } catch (Exception e) {
                            log.warn("帖子点赞数量缓存回填失败，postId:{}", dto.getId(), e);
                        }
                    }
                }

                // 填充结果
                for (PostConciseDTO post : posts) {
                    if (redisCountMap.containsKey(post.getId())) {
                        post.setIsLike(false);
                        post.setLikeCount(redisCountMap.get(post.getId()));
                    } else {
                        PostConciseDTO dbDto = dbMissMap.get(post.getId());
                        if (dbDto != null) {
                            post.setIsLike(false);
                            post.setLikeCount(dbDto.getLikeCount());
                        } else {
                            post.setIsLike(false);
                            post.setLikeCount(0L);
                        }
                    }
                }
            }
        }
        // 封装vo对象返回
        CursorPageVO<PostConciseDTO> vo = new CursorPageVO<>();
        vo.setList(posts);
        if (!posts.isEmpty()) {
            Boolean hasMore = posts.size() > pageSize;
            if (hasMore) {
                posts.remove(posts.size() - 1);
            }
            PostConciseDTO lastItem = posts.get(posts.size() - 1);
            PostCursor nextCursor = new PostCursor();
            if (Integer.valueOf(1).equals(selectDTO.getSortId())) {
                nextCursor.setMainVal(lastItem.getCreateTime());
            } else {
                nextCursor.setMainVal(lastItem.getLikeCount());
            }
            nextCursor.setPostId(lastItem.getId());
            nextCursor.setSortId(selectDTO.getSortId());
            nextCursor.setSequence(selectDTO.getSequence());
            try {
                String nextCursorJson = objectMapper.writeValueAsString(nextCursor);
                vo.setNextCursor(nextCursorJson);
            } catch (Exception e) {
                log.warn("生成游标json异常", e);
                vo.setNextCursor(null);
                hasMore = false;
            }
            vo.setHasMore(hasMore);
        } else {
            vo.setNextCursor(null);
            vo.setHasMore(false);
        }
        return vo;
    }

    @Override
    public PostDTO getPostDetail(Long postId) {
        Long userId = BaseContext.getCurrentId();
        Post post = postMapper.getPostById(postId);
        if (post == null || PostStatusEnum.DELETE.getCode().equals(post.getStatus())) {
            throw new PostException("该帖子不存在");
        }
        if (PostStatusEnum.DRAFT.getCode().equals(post.getStatus())
                && (userId == null || !userId.equals(post.getUserId()))) {
            throw new PostException("该帖子不存在");
        }
        PostDTO postDTO = new PostDTO();
        BeanUtils.copyProperties(post, postDTO);
        postDTO.setIsAuthor(userId != null && userId.equals(post.getUserId()));
        postDTO.setIsLike(Boolean.FALSE);
        try {
            if (userId != null) {
                postDTO.setIsLike(Boolean.TRUE.equals(stringRedisTemplate.opsForSet().isMember("like:post:" + postDTO.getId(), String.valueOf(userId))));
            }else {
                postDTO.setIsLike(Boolean.FALSE);
            }
            String likeCount = stringRedisTemplate.opsForValue().get("like:count:" + postDTO.getId());
            postDTO.setLikeCount(likeCount == null ? 0L : Long.valueOf(likeCount));
        } catch (RedisConnectionFailureException | RedisSystemException e) {
            log.warn("Redis 不可用，降级查库", e);
            if(userId!=null){
                PostDTO likeAndCount = postMapper.getIsLikeAndLikeCountPost(userId,postId);
                if (likeAndCount != null) {
                    postDTO.setIsLike(likeAndCount.getIsLike());
                    postDTO.setLikeCount(likeAndCount.getLikeCount());
                } else {
                    postDTO.setIsLike(false);
                    postDTO.setLikeCount(0L);
                }
            }else {
                postDTO.setIsLike(Boolean.FALSE);
                PostDTO count = postMapper.getLikeCountPost(postId);
                postDTO.setLikeCount(count != null ? count.getLikeCount() : 0L);
            }
        }

        return postDTO;
    }

    @Override
    public CursorPageVO<CommentVO> getComments(CommentPageDTO commentPageDTO) {
        Integer pageSize = commentPageDTO.getPageSize();
        if(pageSize==null){
            pageSize = 10;
        }else if(pageSize<1 || pageSize>50){
            pageSize = 10;
        }
        String cursorValue = commentPageDTO.getCursorValue();
        Integer cursorId = commentPageDTO.getCursorId();
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new LoginException("请先登录~");
        }
        String key = BLACK +  userId;
        Set<Long> blackUserIdSet = new HashSet<>();
        try{
            Set<String> blackUserIdSetStr = stringRedisTemplate.opsForSet().members(key);
            if(blackUserIdSetStr != null){
                for (String userIdStr : blackUserIdSetStr) {
                    if ("EMPTY".equals(userIdStr)) {
                        continue;
                    }
                    try {
                        blackUserIdSet.add(Long.valueOf(userIdStr));
                    } catch (NumberFormatException e) {
                        log.warn("黑名单脏数据，类型转换错误，value:{}", userIdStr, e);
                    }
                }
            }else {
                Set<Long> tempSet = userMapper.queryBlackAuthorByUserId(userId);
                if (tempSet != null) {
                    blackUserIdSet = tempSet;
                    stringRedisTemplate.opsForSet().add(key, tempSet.stream().map(String::valueOf).toArray(String[]::new));
                    stringRedisTemplate.expire(key, 1, TimeUnit.HOURS);
                }else {
                    stringRedisTemplate.opsForSet().add(key,"EMPTY");
                    stringRedisTemplate.expire(key, 1, TimeUnit.HOURS);
                }
            }
        }catch (RedisConnectionFailureException | RedisSystemException e){
            log.warn("Redis 不可用，降级查库", e);
            Set<Long> tempSet = userMapper.queryBlackAuthorByUserId(userId);
            if (tempSet != null && !tempSet.isEmpty()) {
                blackUserIdSet = tempSet;
            }
        }
        List<CommentVO> comments = commentMapper.selectAllCommentByPostId(commentPageDTO.getPostId(),blackUserIdSet,cursorValue,cursorId,pageSize+1);

        CursorPageVO<CommentVO> vo = new CursorPageVO<>();
        Object nextCursor;
        boolean hasMore;
        Long nextCursorId;
        if(comments.size()>pageSize){
            hasMore = true;
            comments.remove(comments.size() -1);
            nextCursor = comments.get(comments.size()-1).getCreateTime();
            nextCursorId = comments.get(comments.size()-1).getId();
        }else{
            hasMore = false;
            nextCursor = null;
            nextCursorId = null;
        }
        vo.setList(comments);
        vo.setHasMore(hasMore);
        vo.setNextCursor(nextCursor);
        vo.setNextCursorId(nextCursorId);

        return vo;
    }

    @Override
    public void sendPost(PostDTO postDTO) {
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new LoginException("请先登录");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new LoginException("用户信息异常");
        }
        String userName = user.getNickname();
        if (userName == null || userName.isBlank()) {
            userName = user.getUsername();
        }
        validatePostForPublish(postDTO.getTitle(), postDTO.getContent());

        Post post = new Post();
        BeanUtils.copyProperties(postDTO, post);
        post.setTitle(postDTO.getTitle().trim());
        post.setUserId(userId);
        post.setUserName(userName);
        post.setStatus(PostStatusEnum.PUBLIC.getCode());

        Integer affectedRows = postMapper.insertPost(post);
        if (affectedRows == 0) {
            throw new PostException("添加帖子失败");
        }
        String content = post.getContent();
        if (content.length() > 70) {
            content = content.substring(0, 70);
        }
        Map<String, Object> postDoc = new HashMap<>();
        postDoc.put("id", post.getId());
        postDoc.put("userName", post.getUserName());
        postDoc.put("title", post.getTitle());
        postDoc.put("content", content);
        postDoc.put("likeCount", 0L);
        postDoc.put("createTime", post.getCreateTime());
        try {
            esPostService.savePostDoc(postDoc, post.getId());
        } catch (Exception e) {
            log.warn("ES 添加帖子文档失败，postId={}", post.getId(), e);
            // TODO:mq延迟处理
        }
    }

    @Override
    public void sendComment(CommentDTO commentDTO) {
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new LoginException("请先登录");
        }
        if (commentDTO.getPostId() == null) {
            throw new PostException("帖子ID不能为空");
        }
        String content = commentDTO.getContent();
        if (content == null || content.trim().isEmpty()) {
            throw new PostException("评论内容不能为空");
        }
        content = content.trim();
        if (content.length() > 1000) {
            throw new PostException("评论不能超过1000字");
        }

        Post post = postMapper.getPostById(commentDTO.getPostId());
        if (post == null || PostStatusEnum.DELETE.getCode().equals(post.getStatus())) {
            throw new PostException("帖子不存在或已删除");
        }
        if (!PostStatusEnum.PUBLIC.getCode().equals(post.getStatus())) {
            throw new PostException("该帖子暂不可评论");
        }

        Comment comment = new Comment();
        BeanUtils.copyProperties(commentDTO, comment);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setStatus(CommentStatusEnum.SUBMIT.getCode());

        if (commentMapper.insertComment(comment) == 0) {
            throw new PostException("评论提交失败，请重试");
        }
    }

    @Override
    public void black(UserBlackDTO userBlacklistDTO) {
        Long targetUser = userBlacklistDTO.getUserBlack();
        Long userId = BaseContext.getCurrentId();
        if(userId == null){
            throw new LoginException("请先登录");
        }
        if (targetUser == null) {
            throw new PostException("被拉黑用户ID不能为空");
        }
        if (targetUser.equals(userId)) {
            throw new PostException("不能拉黑自己");
        }
        UserBlacklist userBlacklist = new UserBlacklist();
        BeanUtils.copyProperties(userBlacklistDTO,userBlacklist);

        userBlacklist.setUserId(userId);
        userBlacklist.setStatus(UserBlacklistEnum.BLACK.getCode());

        Boolean isBlack;
        try {
            isBlack = stringRedisTemplate.opsForSet().isMember("black:user:" + userId, targetUser.toString());
        } catch (RedisConnectionFailureException | RedisSystemException e) {
            isBlack = postMapper.isBlacked(userId,targetUser);
        }
        if (Boolean.TRUE.equals(isBlack)) {
            throw new PostException("该用户已被拉黑");
        }
        userMapper.insertblack(userBlacklist);
        try {
            stringRedisTemplate.opsForSet().add("black:user:" + userId, targetUser.toString());
            stringRedisTemplate.expire("black:user:" + userId, 1, TimeUnit.HOURS);
        } catch (RedisConnectionFailureException | RedisSystemException e) {
            log.warn("Redis 不可用，黑名单缓存更新失败", e);
        }
    }

    @Override
    public void cancelBlack(UserBlackDTO userBlacklistDTO) {
        Long userId = BaseContext.getCurrentId();
        Long targetUser = userBlacklistDTO.getUserBlack();
        if(userId == null){
            throw new LoginException("请先登录");
        }
        if (targetUser == null) {
            throw new PostException("被拉黑用户ID不能为空");
        }
        if (targetUser.equals(userId)) {
            throw new PostException("不能拉黑自己");
        }

        UserBlacklist userBlacklist = new UserBlacklist();
        BeanUtils.copyProperties(userBlacklistDTO,userBlacklist);
        userBlacklist.setStatus(UserBlacklistEnum.UNLOCK.getCode());
        userBlacklist.setUserId(userId);

        Boolean isBlack;
        try {
            isBlack = stringRedisTemplate.opsForSet().isMember("black:user:" + userId, targetUser);
        }catch (RedisConnectionFailureException | RedisSystemException e){
            isBlack = postMapper.isBlacked(userId,targetUser);
        }
        if (Boolean.FALSE.equals(isBlack)) {
            throw new PostException("该用户未被拉黑");
        }
        userMapper.insertblack(userBlacklist);
        try {
            stringRedisTemplate.opsForSet().remove("black:user:" + userId, targetUser);
        }catch (RedisConnectionFailureException | RedisSystemException e){
            log.warn("Redis 不可用，黑名单缓存更新失败", e);
        }
    }

    @Override
    public void likePost(LikeDTO likeDTO) {
        Long userId = BaseContext.getCurrentId();
        Long postId = likeDTO.getPostId();
        if (userId == null) {
            throw new LoginException("请先登录");
        }
        if (postId == null) {
            throw new PostException("postId不能为空");
        }
        Boolean isLike = likeDTO.getLiked();

        try {
            String postLikeKey = "like:post:" + postId;
            String countKey = "like:count:" + postId;

            List<String> keyList = Arrays.asList(postLikeKey, countKey);
            String target = Boolean.TRUE.equals(likeDTO.getLiked()) ? "1" : "0";
            List<Object> argv = Arrays.asList(userId.toString(), target);
            stringRedisTemplate.execute(likeRedisScript, keyList, argv.toArray());

            try {
                LikeEvent likeEvent = new LikeEvent();
                likeEvent.setPostId(postId);
                likeEvent.setUserId(userId);
                likeEvent.setOperateType("1".equals(target) ? 1 : 0);
                likeEvent.setCreateTime(LocalDateTime.now());

                rabbitTemplate.convertAndSend(RabbitLikeConfig.LIKE_EXCHANGE, RabbitLikeConfig.LIKE_ROUTING_KEY, likeEvent);
            }catch (Exception e){
                log.error("发送点赞消息到 RabbitMQ 失败", e);
                LikePost like = new LikePost();
                like.setPostId(postId);
                like.setUserId(userId);
                like.setStatus(isLike ? LikeStatusEnum.LIKE.getCode() : LikeStatusEnum.CANCEL.getCode());
                postMapper.insertLike(like);
            }
        }catch (RedisConnectionFailureException | RedisSystemException e){
            log.warn("Redis 不可用，降级直接操作数据库", e);
            LikePost like = new LikePost();
            like.setPostId(postId);
            like.setUserId(userId);
            like.setStatus(isLike ? LikeStatusEnum.LIKE.getCode() : LikeStatusEnum.CANCEL.getCode());
            postMapper.insertLike(like);
        }
    }

    @Override
    public void editPost(PostEditDTO postEditDTO) {
        Post dbPost = postMapper.getPostById(postEditDTO.getPostId());
        if(dbPost == null || PostStatusEnum.DELETE.getCode().equals(dbPost.getStatus())){
            throw new PostException("帖子不存在");
        }
        Long loginUserId = BaseContext.getCurrentId();
        if(loginUserId == null){
            throw new LoginException("请登录");
        }
        if(!loginUserId.equals(dbPost.getUserId())){
            throw new PostException("无权限编辑该帖子");
        }
        if (PostStatusEnum.DRAFT.getCode().equals(dbPost.getStatus())) {
            validateDraft(postEditDTO.getTitle(), postEditDTO.getContent());
        } else {
            validatePostForPublish(postEditDTO.getTitle(), postEditDTO.getContent());
        }
        dbPost.setTitle(postEditDTO.getTitle().trim());
        dbPost.setContent(postEditDTO.getContent());
        dbPost.setCategoryId(postEditDTO.getCategoryId());
        int affectedRows = postMapper.updatePost(dbPost);
        if (affectedRows == 0) {
            throw new PostException("数据已被他人修改，请刷新后重试");
        }
    }

    @Override
    public Boolean isAuthor(Long postId) {
        // TODO:已在getDetail里面添加isAuthor字段，建议舍弃这个方法，减少一次数据库查询
        Post post = postMapper.getPostById(postId);
        if(post == null){
            throw new PostException("帖子不存在");
        }
        Long loginUserId = BaseContext.getCurrentId();
        if(loginUserId == null){
            return false;
        }
        return loginUserId.equals(post.getUserId());
    }

    @Override
    public void deletePost(Long postId) {
        Post dbPost = postMapper.getPostById(postId);
        if(dbPost == null){
            throw new PostException("帖子不存在");
        }
        if(PostStatusEnum.DELETE.getCode().equals(dbPost.getStatus())){
            throw new PostException("帖子已删除");
        }
        Long loginUserId = BaseContext.getCurrentId();
        if(loginUserId == null){
            throw new LoginException("请登录");
        }
        if(!loginUserId.equals(dbPost.getUserId())){
            throw new PostException("无权限删除帖子");
        }

        boolean wasPublic = PostStatusEnum.PUBLIC.getCode().equals(dbPost.getStatus());
        Post post = new Post();
        post.setId(postId);
        post.setVersion(dbPost.getVersion());
        post.setStatus(PostStatusEnum.DELETE.getCode());
        Integer affectedRows = postMapper.updatePost(post);
        if(affectedRows == 0){
            throw new PostException("删除帖子失败");
        }

        try {
            stringRedisTemplate.delete("like:post:" + postId);
            stringRedisTemplate.delete("like:count:" + postId);
            if (wasPublic) {
                stringRedisTemplate.opsForHash().increment("user:count:" + loginUserId, "postCount", -1);
            }
        } catch (RedisSystemException | RedisConnectionFailureException e) {
            log.error("删除帖子时清理 Redis 缓存失败", e);
        }

        try {
            esPostService.deletePostDoc(postId);
        } catch (Exception e) {
            log.error("ES 删除帖子文档失败，postId={}", postId, e);
            // TODO:mq延迟处理
        }
    }

    @Override
    public void draft(PostDTO postDTO) {
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new LoginException("请先登录");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new LoginException("用户信息异常");
        }
        validateDraft(postDTO.getTitle(), postDTO.getContent());
        String userName = user.getNickname();
        if (userName == null || userName.isBlank()) {
            userName = user.getUsername();
        }

        Post post = new Post();
        BeanUtils.copyProperties(postDTO, post);
        post.setTitle(postDTO.getTitle().trim());
        post.setUserId(userId);
        post.setUserName(userName);
        post.setStatus(PostStatusEnum.DRAFT.getCode());

        Integer affectedRows = postMapper.insertPost(post);
        if (affectedRows == 0) {
            throw new PostException("保存草稿失败");
        }
    }

    @Override
    public CursorPageVO<PostConciseDTO> getDraftsList(DraftPageDTO  draftPageDTO) {
        Integer pageSize = draftPageDTO.getPageSize();
        Long userId = BaseContext.getCurrentId();
        String cursorValue = draftPageDTO.getCursorValue();
        Long cursorId = draftPageDTO.getCursorId();

        List<PostConciseDTO> drafts = postMapper.getDrafts(userId,PostStatusEnum.DRAFT.getCode(),cursorValue,cursorId,pageSize+1);

        CursorPageVO<PostConciseDTO> vo = new CursorPageVO<>();
        boolean hasMore;
        Object nextCursor;
        Long nextCursorId;
        if(drafts.size() > pageSize){
            hasMore = true;
            drafts.remove(drafts.size() -1);
            nextCursor = drafts.get(drafts.size()-1).getCreateTime();
            nextCursorId = drafts.get(drafts.size()-1).getId();
        }else{
            hasMore = false;
            nextCursor = null;
            nextCursorId = null;
        }

        vo.setList(drafts);
        vo.setHasMore(hasMore);
        vo.setNextCursor(nextCursor);
        vo.setNextCursorId(nextCursorId);

        return vo;
    }

    @Override
    public void submitPost(Long postId) {
        Post post = postMapper.getPostById(postId);
        if(post == null){
            throw new PostException("该帖子不存在");
        }
        Long loginUserId = BaseContext.getCurrentId();
        if(loginUserId == null){
            throw new LoginException("请先登录");
        }
        Long userId = post.getUserId();
        if(!userId.equals(loginUserId)){
            throw new PostException("无权限提交该帖子");
        }
        if (PostStatusEnum.DELETE.getCode().equals(post.getStatus())) {
            throw new PostException("该帖子已删除");
        }
        if (!PostStatusEnum.DRAFT.getCode().equals(post.getStatus())) {
            throw new PostException("只有草稿才能提交");
        }
        validatePostForPublish(post.getTitle(), post.getContent());
        post.setStatus(PostStatusEnum.PUBLIC.getCode());
        Integer affectRows = postMapper.updatePost(post);
        if (affectRows == 0) {
            throw new PostException("提交失败，请重试");
        }

        try {
            stringRedisTemplate.opsForHash().increment("user:count:" + loginUserId, "postCount", 1);
        } catch (RedisConnectionFailureException | RedisSystemException e) {
            log.warn("更新用户发帖计数失败", e);
        }

        Map<String, Object> postDoc = new HashMap<>();
        postDoc.put("id", post.getId());
        postDoc.put("userName", post.getUserName());
        postDoc.put("title", post.getTitle());
        postDoc.put("content", post.getContent());
        postDoc.put("likeCount", post.getLikeCount() == null ? 0L : post.getLikeCount());
        postDoc.put("createTime", post.getCreateTime());
        try {
            esPostService.savePostDoc(postDoc,post.getId());
        } catch (Exception e) {
            log.warn("ES 添加帖子文档失败，postId={}", post.getId(), e);
            // TODO:mq延迟处理
        }
    }

    @Override
    public CursorPageVO<PostConciseDTO> likes(PostPageDTO postPageDTO) {
        Integer pageSize = postPageDTO.getPageSize();
        String cursorValue = postPageDTO.getCursorValue();
        Long cursorId = postPageDTO.getCursorId();
        Long userId = postPageDTO.getUserId();
        if(userId == null){
            throw new LoginException("请先登录");
        }

        List<PostConciseDTO> likes = postMapper.getLikes(userId,cursorValue,cursorId,pageSize+1);
        for( PostConciseDTO like : likes ){
            String content = like.getContent();
            String contentSummary = "";
            if (content != null) {
                if(content.length() >= 70){
                    contentSummary = content.substring(0,70)+"…";
                }else{
                    contentSummary = content;
                }
            }
            like.setContent(contentSummary);
        }

        if (!likes.isEmpty()) {
            try {
                List<Object> pipelineResults = stringRedisTemplate.executePipelined((RedisCallback<Object>) connection -> {
                    for (PostConciseDTO post : likes) {
                        connection.sIsMember(("like:post:" + post.getId()).getBytes(), userId.toString().getBytes());
                        connection.get(("like:count:" + post.getId()).getBytes());
                    }
                    return null;
                });
                int index = 0;
                for (PostConciseDTO post : likes) {
                    Boolean isLiked = (Boolean) pipelineResults.get(index++);
                    post.setIsLike(Boolean.TRUE.equals(isLiked));
                    String likeStr = (String) pipelineResults.get(index++);
                    Long likeCount = likeStr == null ? 0L : Long.valueOf(likeStr);
                    post.setLikeCount(likeCount);
                }
            } catch (RedisConnectionFailureException | RedisSystemException e) {
                log.warn("Redis不可用，正在查数据库");
                List<PostConciseDTO> dbResult = postMapper.getOtherIsLikeAndLikeCount(likes,userId);
                Map<Long, PostConciseDTO> map = dbResult.stream()
                        .collect(Collectors.toMap(PostConciseDTO::getId, Function.identity()));
                for (PostConciseDTO post : likes) {
                    PostConciseDTO dbPost = map.get(post.getId());
                    if (dbPost != null) {
                        post.setIsLike(dbPost.getIsLike());
                        post.setLikeCount(dbPost.getLikeCount());
                    } else {
                        post.setIsLike(false);
                        post.setLikeCount(0L);
                    }
                }
            }
        }

        CursorPageVO<PostConciseDTO> vo = new CursorPageVO<>();
        boolean hasMore;
        Object nextCursor;
        Long nextCursorId;
        if(likes.size() > pageSize){
            hasMore = true;
            likes.remove(likes.size() -1);
            nextCursor = likes.get(likes.size()-1).getCreateTime();
            nextCursorId = likes.get(likes.size()-1).getId();
        }else{
            hasMore = false;
            nextCursor = null;
            nextCursorId = null;
        }

        vo.setList(likes);
        vo.setHasMore(hasMore);
        vo.setNextCursor(nextCursor);
        vo.setNextCursorId(nextCursorId);

        return vo;
    }

    @Override
    public void setDraft(Long postId) {
        Long loginUserId = BaseContext.getCurrentId();
        if (loginUserId == null) {
            throw new LoginException("请先登录");
        }
        Post post = postMapper.getPostById(postId);
        if(post == null){
            throw new PostException("该帖子不存在");
        }
        if(!loginUserId.equals(post.getUserId())){
            throw new PostException("您无权限修改");
        }
        if (!PostStatusEnum.PUBLIC.getCode().equals(post.getStatus())) {
            throw new PostException("只有公开帖子才能撤回为草稿");
        }
        post.setStatus(PostStatusEnum.DRAFT.getCode());
        int affectedRows = postMapper.updatePost(post);
        if (affectedRows == 0) {
            throw new PostException("撤回失败，请重试");
        }

        try {
            stringRedisTemplate.opsForHash().increment("user:count:"+loginUserId,"postCount",-1);
        } catch (RedisConnectionFailureException | RedisSystemException e) {
            log.info("Redis异常，稍后重试");
        }

        try {
            esPostService.deletePostDoc(postId);
        } catch (Exception e) {
            log.error("ES 删除帖子文档失败，postId={}", postId, e);
            // TODO
        }
    }

    @Override
    public CursorPageVO<Map<String, Object>> searchPost(String keyword, int pageSize, Object cursorValue, Long cursorId) {
        CursorPageVO<Map<String, Object>> posts = new CursorPageVO<>();
        try {
            posts = esPostService.searchPostByCursor(keyword, pageSize, cursorValue, cursorId);
        } catch (IOException e) {
            log.error("ES查询发生异常", e);
            posts.setList(Collections.emptyList());
            posts.setHasMore(false);
        }
        return posts;
    }

    private void validatePostForPublish(String title, String content) {
        if (title == null || title.trim().isEmpty()) {
            throw new PostException("标题不能为空");
        }
        if (title.trim().length() > 100) {
            throw new PostException("标题不能超过100字");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new PostException("内容不能为空");
        }
        if (content.length() > 2000) {
            throw new PostException("内容不能超过2000字");
        }
    }

    private void validateDraft(String title, String content) {
        if (title == null || title.trim().isEmpty()) {
            throw new PostException("标题不能为空");
        }
        if (title.trim().length() > 100) {
            throw new PostException("标题不能超过100字");
        }
        if (content != null && content.length() > 2000) {
            throw new PostException("内容不能超过2000字");
        }
    }

}

