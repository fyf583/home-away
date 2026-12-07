package com.fyf.service.impl;

import com.fyf.config.RabbitLetterConfig;
import com.fyf.dto.LetterDTO;
import com.fyf.dto.LetterPageDTO;
import com.fyf.dto.UserBlackDTO;
import com.fyf.entity.Letter;
import com.fyf.entity.UserBlacklist;
import com.fyf.enumeration.LetterStatusEnum;
import com.fyf.enumeration.LetterTypeEnum;
import com.fyf.enumeration.ReplyOrNotEnum;
import com.fyf.enumeration.UserBlacklistEnum;
import com.fyf.exception.LetterException;
import com.fyf.exception.LoginException;
import com.fyf.exception.UserException;
import com.fyf.mapper.BottleMapper;
import com.fyf.mapper.UserMapper;
import com.fyf.service.BottleService;
import com.fyf.utils.BaseContext;
import com.fyf.vo.CursorPageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Slf4j
public class BottleServiceImpl implements BottleService {
    @Autowired
    private BottleMapper bottleMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private RabbitTemplate rabbitTemplate;

    public static final Integer MAX_RETRY_COUNT = 10;

    @Override
    public LetterDTO getLetter() {
        int getCount=0;
        Long userId = BaseContext.getCurrentId();
        if(userId==null) {
            throw new LoginException("请先登录");
        }

        while(getCount<MAX_RETRY_COUNT) {
            String letterid = stringRedisTemplate.opsForSet().pop("bottle:letter:pool");
            if (letterid == null) {
                throw new LetterException("哎呀，大海里暂时无漂流瓶呢！");
            }
            Long letterId = null;
            try {
                letterId = Long.valueOf(letterid);
            } catch (NumberFormatException e) {
                log.warn("Redis 中非法瓶子ID: {}", letterid);
                getCount++;
                continue;
            }
            Letter letter = bottleMapper.getLetterById(letterId);
            if (letter == null) {
                getCount++;
                continue;
            }
            Boolean checked;
            try {
                checked = stringRedisTemplate.opsForSet().isMember("user:black:"+userId,letter.getUserId().toString());
            } catch (RedisSystemException | RedisConnectionFailureException e) {
                log.info("Redis暂时没用，改查数据库");
                checked = bottleMapper.checkBlackOrNot(userId,letter.getUserId());
            }
            if (Boolean.FALSE.equals(checked)) {
                Integer oldStatus = letter.getStatus();
                letter.setStatus(LetterStatusEnum.RECEIVE.getCode());
                letter.setRelatedUser(userId);
                int row = bottleMapper.updateLetter(letter,oldStatus);
                if(row == 1){
                    LetterDTO letterDTO = new LetterDTO();
                    BeanUtils.copyProperties(letter, letterDTO);
                    return letterDTO;
                }else{
                    getCount++;
                    continue;
                }
            }
            boolean added = false;
            for (int i = 0; i < 3; i++) {
                try {
                    stringRedisTemplate.opsForSet().add("bottle:letter:pool", letterid);
                    added = true;
                    break;
                } catch (RedisSystemException | RedisConnectionFailureException e) {
                    log.warn("Redis 放回失败，第 {} 次重试", i + 1);
                }
            }
            if (!added) {
                try {
                    rabbitTemplate.convertAndSend(RabbitLetterConfig.LETTER_EXCHANGE, RabbitLetterConfig.LETTER_ROUTING_KEY, letterid);
                } catch (Exception ex) {
                    log.error("MQ 发送失败，瓶子 {} 可能丢失", letterid, ex);
                }
            }
        }
        throw new LetterException("暂时没有合适的漂流瓶，请稍后再来");
    }

    @Override
    public void send(LetterDTO letterDTO) {
        if (letterDTO.getArticle() == null || letterDTO.getArticle().trim().isEmpty()) {
            throw new LetterException("信件内容不能为空");
        }
        if (letterDTO.getArticle().length() > 1000) {
            throw new LetterException("信件内容不能超过1000字");
        }

        Letter letter = new Letter();
        letter.setReplyOrNot(letterDTO.getReplyOrNot());
        letter.setArticle(letterDTO.getArticle());

        Long userId = BaseContext.getCurrentId();
        if(userId==null) {
            throw new LoginException("请先登录");
        }
        letter.setUserId(userId);

        letter.setType(LetterTypeEnum.ORIGINATE.getCode());
        letter.setStatus(LetterStatusEnum.SUBMIT.getCode());

        Integer affectedRows = bottleMapper.insertLetter(letter);
        if (affectedRows == 0) {
            throw new LetterException("发送信件失败");
        }

        try {
            stringRedisTemplate.opsForSet().add("bottle:letter:pool", String.valueOf(letter.getId()));
            long ttl = 7L * 24 * 60 * 60 * 1000;
            rabbitTemplate.convertAndSend(RabbitLetterConfig.LETTER_EXCHANGE, RabbitLetterConfig.LETTER_ROUTING_KEY_EXPIRED, letter.getId(),msg->{
                msg.getMessageProperties().setExpiration(String.valueOf(ttl));
                return msg;
            });
        } catch (RedisSystemException | RedisConnectionFailureException e) {
            log.warn("Redis暂时不可用，发送mq定时任务");
            rabbitTemplate.convertAndSend(RabbitLetterConfig.LETTER_EXCHANGE, RabbitLetterConfig.LETTER_ROUTING_KEY, letter.getId());
        }

        try {
            stringRedisTemplate.opsForHash().increment("user:count:"+userId,"letterCount",1);
        } catch (RedisSystemException | RedisConnectionFailureException e) {
            // 设置了主页信息过期时间为一天，非重要消息一段时间不同步可以接受
            log.warn("更新主页信件数失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reply(LetterDTO letterDTO) {
        if (letterDTO.getArticle() == null || letterDTO.getArticle().trim().isEmpty()) {
            throw new LetterException("回复内容不能为空");
        }
        if (letterDTO.getRelatedId() == null) {
            throw new LetterException("目标信件ID不能为空");
        }

        Long userId = BaseContext.getCurrentId();
        if(userId==null) {
            throw new LoginException("请先登录");
        }

        Long relatedId = letterDTO.getRelatedId();
        Letter letter = bottleMapper.getLetterById(relatedId);
        if (letter == null) {
            throw new LetterException("目标信件不存在，回复失败");
        }

        if (LetterStatusEnum.DELETE.getCode().equals(letter.getStatus())) {
            throw new LetterException("该信件已被删除，无法回复");
        }
        if (ReplyOrNotEnum.NO.getCode().equals(letter.getReplyOrNot())) {
            throw new LetterException("该信件不允许回复");
        }

        // 自动填充type，status等信息
        Letter newLetter = new Letter();
        newLetter.setArticle(letterDTO.getArticle());
        newLetter.setReplyOrNot(letterDTO.getReplyOrNot());
        newLetter.setRelatedId(null);
        newLetter.setType(LetterTypeEnum.REPLY.getCode());
        newLetter.setStatus(LetterStatusEnum.SUBMIT.getCode());
        newLetter.setUserId(userId);
        newLetter.setRelatedUser(letter.getUserId());
        newLetter.setBeforeId(letter.getId());

        // 加入数据库
        Integer affectedRows = bottleMapper.insertLetter(newLetter);
        if(affectedRows==0){
            throw new LetterException("回复信件失败");
        }

        Integer oldStatus = letter.getStatus();
        letter.setRelatedId(newLetter.getId());
        Integer updatedRows = bottleMapper.updateLetter(letter,oldStatus);
        if(updatedRows==0){
            throw new LetterException("回复信件失败");
        }

        
    }

    @Override
    public CursorPageVO<LetterDTO> getReplys(LetterDTO letterDTO,LetterPageDTO letterPageDTO) {
        Integer pageSize = letterPageDTO.getPageSize();
        String cursorValue = letterPageDTO.getCursorValue();
        Long cursorId = letterPageDTO.getCursorId();
        if(pageSize == null){
            pageSize = 5;
        } else if(pageSize < 1 || pageSize > 50){
            pageSize = 5;
        }
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new LoginException("请先登录~");
        }

        Long status = letterDTO.getStatus();
        Set<Long> black = new HashSet<>();
        try {
            Set<String> members = stringRedisTemplate.opsForSet().members("user:black:" + userId);
            if(members != null && members.size() > 0){
                for (String member : members) {
                    Long memberId = null;
                    try {
                        memberId = Long.parseLong(member);
                    } catch (NumberFormatException e) {
                        log.warn("非法黑名单成员ID: {}", memberId);
                    }
                    black.add(memberId);
                }
            }
        } catch (RedisSystemException | RedisConnectionFailureException e) {
            black = userMapper.queryBlackAuthorByUserId(userId);
        }
        List<LetterDTO> replys = bottleMapper.getReplysByUserId(userId,status,black,pageSize+1,cursorValue,cursorId);

        CursorPageVO<LetterDTO> vo = new CursorPageVO<>();
        boolean hasMore = false;
        Object nextCursor = null;
        Long nextCursorId = null;
        if(replys.size()>pageSize){
            hasMore = true;
            replys.remove(replys.size() -1);
            nextCursor = replys.get(replys.size()-1).getCreateTime();
            nextCursorId = replys.get(replys.size()-1).getId();
        }else{
            hasMore = false;
            nextCursor = null;
            nextCursorId = null;
        }
        vo.setHasMore(hasMore);
        vo.setNextCursor(nextCursor);
        vo.setNextCursorId(nextCursorId);

        if(replys!=null||replys.size()>0){
            List<Long> beforeIdList = new ArrayList<>();
            for(LetterDTO reply : replys) {
                if(reply.getBeforeId() != null){
                    beforeIdList.add(reply.getBeforeId());
                }
            }
            if(!beforeIdList.isEmpty()){
                Map<Long, Map<String,Object>> idRowMap = bottleMapper.getTextsByIds(beforeIdList);
                if(idRowMap != null){
                    for(LetterDTO reply : replys){
                        Long beforeId = reply.getBeforeId();
                        if(idRowMap.containsKey(beforeId)){
                            String text = (String) idRowMap.get(beforeId).get("text");
                            reply.setText(text);
                        }else{
                            reply.setText(null);
                        }
                    }
                }
            }
        }

        vo.setList(replys);
        return vo;
    }

    @Override
    public CursorPageVO<LetterDTO> myReplys(LetterPageDTO letterPageDTO) {
        Integer pageSize = letterPageDTO.getPageSize();
        String cursorValue = letterPageDTO.getCursorValue();
        Long cursorId = letterPageDTO.getCursorId();
        if(pageSize==null){
            pageSize = 5;
        }else if(pageSize<1 || pageSize>50){
            pageSize = 5;
        }
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new LoginException("请先登录~");
        }

        Set<Long> black = new HashSet<>();
        try {
            Set<String> members = stringRedisTemplate.opsForSet().members("user:black:" + userId);
            if(members != null && members.size() > 0){
                for (String member : members) {
                    Long memberId = null;
                    try {
                        memberId = Long.parseLong(member);
                    } catch (NumberFormatException e) {
                        log.warn("非法黑名单成员ID: {}", memberId);
                    }
                    black.add(memberId);
                }
            }
        } catch (RedisSystemException | RedisConnectionFailureException e) {
            black = userMapper.queryBlackAuthorByUserId(userId);
        }
        List<LetterDTO> replys = bottleMapper.myReplys(userId,black,pageSize+1,cursorValue,cursorId);

        CursorPageVO<LetterDTO> vo = new CursorPageVO<>();
        Object nextCursor;
        boolean hasMore;
        Long nextCursorId;
        if(replys.size()>pageSize){
            hasMore = true;
            replys.remove(replys.size() -1);
            nextCursor = replys.get(replys.size()-1).getCreateTime();
            nextCursorId = replys.get(replys.size()-1).getId();
        }else{
            hasMore = false;
            nextCursor = null;
            nextCursorId = null;
        }
        vo.setHasMore(hasMore);
        vo.setNextCursor(nextCursor);
        vo.setNextCursorId(nextCursorId);

        if(replys != null && replys.size() > 0){
            List<Long> beforeIdList = new ArrayList<>();
            for(LetterDTO reply : replys) {
                if(reply.getBeforeId() != null){
                    beforeIdList.add(reply.getBeforeId());
                }
            }
            if(!beforeIdList.isEmpty()){
                Map<Long, Map<String,Object>> idRowMap = bottleMapper.getTextsByIds(beforeIdList);
                for(LetterDTO reply : replys){
                    if(idRowMap == null){
                        break;
                    }
                    Long beforeId = reply.getBeforeId();
                    if(idRowMap.containsKey(beforeId)){
                        String text = (String) idRowMap.get(beforeId).get("text");
                        reply.setText(text);
                    }else{
                        reply.setText(null);
                    }
                }
            }
        }
        vo.setList(replys);

        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addBlack(UserBlackDTO userBlacklistDTO) {
        Long blackId = userBlacklistDTO.getUserBlack();
        if(blackId == null){
            throw new LetterException("拉黑人的id不能为空");
        }
        Long userId = BaseContext.getCurrentId();
        if(userId == null){
            throw new LoginException("请先登录");
        }
        Boolean check = userMapper.isBlack(userId, blackId);
        if(check){
            throw new UserException("该用户已被拉黑");
        }

        UserBlacklist userBlacklist = new UserBlacklist();
        userBlacklist.setUserBlack(blackId);
        userBlacklist.setUserId(userId);
        userBlacklist.setStatus(UserBlacklistEnum.BLACK.getCode());

        Integer affectedRows = userMapper.insertblack(userBlacklist);
        if(affectedRows == 0){
            throw new UserException("拉黑用户失败");
        }
        try {
            stringRedisTemplate.opsForSet().add("user:black:"+userId,blackId.toString());
        }catch (RedisSystemException | RedisConnectionFailureException e){
            log.warn("Redis暂时没用，发送mq");
            // TODO:拉黑
            // rabbitTemplate.convertAndSend();
        }
    }

    @Override
    public CursorPageVO<LetterDTO> getAll(LetterPageDTO  letterPageDTO) {
        Integer pageSize = letterPageDTO.getPageSize();
        String cursorValue = letterPageDTO.getCursorValue();
        Long cursorId = letterPageDTO.getCursorId();
        if(pageSize==null){
            pageSize = 5;
        }else if(pageSize<1 || pageSize>50){
            pageSize = 5;
        }
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new LoginException("请先登录~");
        }

        Set<Long> black = new HashSet<>();
        try {
            Set<String> members = stringRedisTemplate.opsForSet().members("user:black:" + userId);
            if(members != null && members.size() > 0){
                for (String member : members) {
                    Long memberId = null;
                    try {
                        memberId = Long.parseLong(member);
                    } catch (NumberFormatException e) {
                        log.warn("非法黑名单成员ID: {}", memberId);
                    }
                    black.add(memberId);
                }
            }
        } catch (RedisSystemException | RedisConnectionFailureException e) {
            black = userMapper.queryBlackAuthorByUserId(userId);
        }
        List<LetterDTO> letters = bottleMapper.getAllLettersById(userId,black,pageSize+1,cursorValue,cursorId);

        CursorPageVO<LetterDTO> vo = new CursorPageVO<>();
        Object nextCursor;
        boolean hasMore;
        Long nextCursorId;
        if(letters.size()>pageSize){
            hasMore = true;
            letters.remove(letters.size() -1);
            nextCursor = letters.get(letters.size()-1).getCreateTime();
            nextCursorId = letters.get(letters.size()-1).getId();
        }else{
            hasMore = false;
            nextCursor = null;
            nextCursorId = null;
        }
        vo.setHasMore(hasMore);
        vo.setNextCursor(nextCursor);
        vo.setNextCursorId(nextCursorId);

        if(letters != null && letters.size() > 0){
            List<Long> beforeIdList = new ArrayList<>();
            for(LetterDTO letter : letters) {
                if(letter.getBeforeId() != null){
                    beforeIdList.add(letter.getBeforeId());
                }
            }
            if(!beforeIdList.isEmpty()){
                Map<Long, Map<String,Object>> idRowMap = bottleMapper.getTextsByIds(beforeIdList);
                for(LetterDTO letter : letters){
                    if(idRowMap == null){
                        break;
                    }
                    Long beforeId = letter.getBeforeId();
                    if(idRowMap.containsKey(beforeId)){
                        String text = (String) idRowMap.get(beforeId).get("text");
                        letter.setText(text);
                    }else{
                        letter.setText(null);
                    }
                }
            }
        }
        vo.setList(letters);

        return vo;
    }
}
