package com.fyf.service.impl;

import com.fyf.dto.CalendarCommentDTO;
import com.fyf.dto.CalendarCommentPageDTO;
import com.fyf.dto.CalendarDTO;
import com.fyf.dto.CalendarPageDTO;
import com.fyf.entity.Calendar;
import com.fyf.entity.CalendarComment;
import com.fyf.enumeration.CalendarStatusEnum;
import com.fyf.enumeration.ScheduleStatusEnum;
import com.fyf.exception.CalendarException;
import com.fyf.exception.LoginException;
import com.fyf.exception.PostException;
import com.fyf.mapper.CalendarMapper;
import com.fyf.service.CalendarService;
import com.fyf.utils.BaseContext;
import com.fyf.vo.CalendarVO;
import com.fyf.vo.CursorPageVO;
import com.fyf.vo.ScheduleCountVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class CalendarServiceImpl implements CalendarService {
    @Autowired
    private CalendarMapper  calendarMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public CursorPageVO<CalendarVO> getSchedule(String date, CalendarPageDTO calendarPageDTO) {
        Integer pageSize = calendarPageDTO.getPageSize();
        pageSize = pageSize == null ? 10 : pageSize;
        String cursorValue = calendarPageDTO.getCursorValue();
        Long cursorId = calendarPageDTO.getCursorId();
        LocalDateTime cursorDateTime = null;
        if (cursorValue != null && !cursorValue.isEmpty()) {
            cursorDateTime = LocalDateTime.parse(cursorValue);
        }
        Long userId = BaseContext.getCurrentId();
        if(userId == null){
            throw new LoginException("请先登录");
        }

        List<CalendarVO> calendarVOList = new ArrayList<>();
        List<CalendarDTO> list = calendarMapper.selectScheduleByDate(date,cursorDateTime,cursorId,pageSize+1);

        CursorPageVO<CalendarVO> vo = new CursorPageVO<>();
        boolean hasMore;
        Object nextCursor = null;
        Long nextCursorId = null;
        if (list.size() > pageSize) {
            hasMore = true;
            list.remove(list.size() - 1);
            if (!list.isEmpty()) {
                nextCursor = list.get(list.size() - 1).getCreateTime();
                nextCursorId = list.get(list.size() - 1).getId();
            }
        } else {
            hasMore = false;
            nextCursor = null;
            nextCursorId = null;
        }
        for(CalendarDTO calendarDTO : list){
            CalendarVO calendarVO = new CalendarVO();
            BeanUtils.copyProperties(calendarDTO,calendarVO);
            if(calendarDTO.getUserId().equals(userId)){
                calendarVO.setIsOwner(true);
            }else {
                calendarVO.setIsOwner(false);
            }
            Long commentCount = calendarMapper.getCommentCountByCalendarId(calendarDTO.getId());
            calendarVO.setCommentCount(commentCount);
            calendarVOList.add(calendarVO);
        }

        vo.setList(calendarVOList);
        vo.setHasMore(hasMore);
        vo.setNextCursor(nextCursor);
        vo.setNextCursorId(nextCursorId);
        return vo;
    }

    @Override
    public void addSchedule(CalendarDTO calendarDTO) {
        Calendar calendar = new Calendar();
        BeanUtils.copyProperties(calendarDTO, calendar);
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new LoginException("请先登录");
        }
        calendar.setUserId(userId);
        calendar.setStatus(ScheduleStatusEnum.SUBMIT.getCode());
        calendarMapper.insertSchedule(calendar);

        try {
            stringRedisTemplate.opsForHash().increment("user:count:"+userId,"calendarCount",1);
        } catch (RedisConnectionFailureException | RedisSystemException e) {
            log.warn("Redis报错，请稍后重试");
        }

    }

    @Override
    public void deleteSchedule(CalendarDTO calendarDTO) {
        Long id = calendarDTO.getId();
        Calendar calendar = calendarMapper.getCalendarById(id);

        Long loginUserId = BaseContext.getCurrentId();
        if (loginUserId == null) {
            throw new LoginException("请先登录");
        }
        Long userId = calendar.getUserId();
        if (!loginUserId.equals(userId)) {
            throw new CalendarException("权限报错，您不能删除");
        }
        Integer status = calendar.getStatus();
        Integer targetStatus = CalendarStatusEnum.DELETED.getCode();
        if (status == targetStatus) {
            throw new CalendarException("该日程已删除");
        }
        calendar.setStatus(targetStatus);
        Integer affectedRows =  calendarMapper.deleteSchedule(calendar);
        if (affectedRows == 0 ){
            throw new CalendarException("删除失败");
        }
    }

    @Override
    public List<ScheduleCountVO> monthSchedule(String year, String month) {
        if (year == null || year.length() != 4 || month == null || month.isEmpty()) {
            throw new CalendarException("年月格式错误");
        }
        String formattedMonth = String.format("%02d", Integer.parseInt(month));
        String date = year + "-" + formattedMonth;
        List<ScheduleCountVO> list = calendarMapper.selectScheduleByMonth(date);
        return list;
    }

    @Override
    public void addComment(CalendarCommentDTO calendarCommentDTO) {
        Long id = calendarCommentDTO.getCalendarId();
        if (id == null) {
            throw new CalendarException("calendarId为null，请重试");
        }
        Calendar calendar = calendarMapper.getCalendarById(id);
        if (calendar == null || calendar.getStatus() == CalendarStatusEnum.DELETED.getCode()) {
            throw new CalendarException("该日程不存在");
        }

        Long loginUserId = BaseContext.getCurrentId();
        if(loginUserId == null){
            throw new LoginException("请先登录");
        }
        String comment = calendarCommentDTO.getComment();
        if(comment == null || comment.trim().isEmpty()){
            throw new CalendarException("评论不能为空");
        }

        Integer targetStatus = ScheduleStatusEnum.SUBMIT.getCode();
        CalendarComment calendarComment = new CalendarComment();
        BeanUtils.copyProperties(calendarCommentDTO, calendarComment);
        calendarComment.setUserId(loginUserId);
        calendarComment.setStatus(targetStatus);

        Integer affectedRows = calendarMapper.insertComment(calendarComment);
        if(affectedRows == 0){
            throw new CalendarException("插入评论失败，请稍后重试");
        }
    }

    @Override
    public CursorPageVO<CalendarCommentDTO> getComments(Long calendarId, CalendarCommentPageDTO calendarCommentPageDTO) {
        Integer pageSize = calendarCommentPageDTO.getPageSize();
        pageSize = pageSize == null ? 10 : pageSize;
        String cursorValue = calendarCommentPageDTO.getCursorValue();
        Long cursorId = calendarCommentPageDTO.getCursorId();
        LocalDateTime cursorDateTime = null;
        if (cursorValue != null && !cursorValue.isEmpty()) {
            try {
                cursorDateTime = LocalDateTime.parse(cursorValue);
            } catch (DateTimeParseException e) {
                throw new CalendarException("游标时间格式错误");
            }
        }
        Long loginUserId = BaseContext.getCurrentId();
        if(loginUserId == null){
            throw new LoginException("请先登录");
        }
        if(calendarId == null){
            throw new CalendarException("日程ID不能为空");
        }

        List<CalendarCommentDTO> calendarCommentDTOList = new ArrayList<>();
        List<CalendarComment> comments = calendarMapper.getComments(calendarId,ScheduleStatusEnum.SUBMIT.getCode(), cursorDateTime, cursorId,pageSize + 1);
        for(CalendarComment comment : comments){
            Long userId = comment.getUserId();
            CalendarCommentDTO calendarCommentDTO = new CalendarCommentDTO();
            BeanUtils.copyProperties(comment,calendarCommentDTO);
            if(loginUserId.equals(userId)){
                calendarCommentDTO.setIsOwner(true);
            }else  {
                calendarCommentDTO.setIsOwner(false);
            }
            calendarCommentDTOList.add(calendarCommentDTO);
        }

        CursorPageVO<CalendarCommentDTO> vo = new CursorPageVO<>();
        boolean hasMore;
        Object nextCursor = null;
        Long nextCursorId = null;

        if (comments.size() > pageSize) {
            hasMore = true;
            comments.remove(comments.size() - 1);
            if (!comments.isEmpty()) {
                nextCursor = comments.get(comments.size() - 1).getCreateTime();
                nextCursorId = comments.get(comments.size() - 1).getId();
            }
        } else {
            hasMore = false;
            nextCursor = null;
            nextCursorId = null;
        }
        vo.setList(calendarCommentDTOList);
        vo.setHasMore(hasMore);
        vo.setNextCursor(nextCursor);
        vo.setNextCursorId(nextCursorId);
        return vo;
    }

    @Override
    public void deleteComment(Long id) {
        Long userId = BaseContext.getCurrentId();
        if(userId==null){
            throw new LoginException("请先登录");
        }
        CalendarComment comment = calendarMapper.getCommentById(id);
        if(comment == null){
            throw new CalendarException("评论不存在");
        }

        if(!userId.equals(comment.getUserId())){
            throw new CalendarException("请不要尝试删除别人的评论哦~");
        }
        if(comment.getStatus().equals(ScheduleStatusEnum.DELETE.getCode())){
            throw new CalendarException("已删除哦~");
        }

        CalendarComment calendarComment = new CalendarComment();
        calendarComment.setId(id);
        calendarComment.setStatus(ScheduleStatusEnum.DELETE.getCode());
        Integer affectedRows = calendarMapper.updateComment(calendarComment);
        if (affectedRows == 0) {
            throw new CalendarException("删除失败，请重试");
        }
    }

    @Override
    public void updateComment(CalendarCommentDTO calendarCommentDTO) {
        Long userId = BaseContext.getCurrentId();
        if(userId==null){
            throw new LoginException("请先登录");
        }
        Long id = calendarCommentDTO.getId();
        if(id==null){
            throw new CalendarException("id不能为空");
        }
        CalendarComment calendarComment = calendarMapper.getCalendarCommentById(id);
        if(calendarComment == null){
            throw new CalendarException("该评论不存在");
        }
        if(!userId.equals(calendarComment.getUserId())){
            throw new CalendarException("请不要修改别人的评论");
        }

        String comment = calendarCommentDTO.getComment();
        if(comment == null || comment.trim().isEmpty()){
            throw new CalendarException("评论内容不能为空");
        }
        CalendarComment newComment = new CalendarComment();
        newComment.setId(id);
        newComment.setComment(comment);
        Integer affectedRows = calendarMapper.updateComment(newComment);
        if (affectedRows == 0) {
            throw new CalendarException("修改失败，请重试");
        }
    }

    @Override
    public void updateSchedule(CalendarDTO calendarDTO) {
        Long userId = BaseContext.getCurrentId();
        if(userId==null){
            throw new LoginException("请先登录");
        }
        Long id = calendarDTO.getId();
        if(id==null){
            throw new CalendarException("id不能为null");
        }
        Calendar calendar = calendarMapper.getCalendarById(id);
        if(calendar == null){
            throw new CalendarException("该日程不存在");
        }
        if(!calendar.getUserId().equals(userId)){
            throw new CalendarException("请不要尝试修改别人的日程哦~");
        }
        if (calendarDTO.getSchedule() == null || calendarDTO.getSchedule().trim().isEmpty()) {
            throw new CalendarException("日程内容不能为空");
        }
        if (calendarDTO.getDate() == null) {
            throw new CalendarException("日期不能为空");
        }

        Calendar newCalendar = new Calendar();
        newCalendar.setId(id);
        newCalendar.setSchedule(calendarDTO.getSchedule());
        newCalendar.setDate(calendarDTO.getDate());
        newCalendar.setVersion(calendar.getVersion());
        Integer affectedRows = calendarMapper.updateSchedule(newCalendar);
        if (affectedRows == 0) {
            throw new CalendarException("修改失败，请重试");
        }
    }

    @Override
    public void completeSchedule(Long calendarId) {
        if(calendarId==null){
            throw new CalendarException("日程id不能为空");
        }
        Long loginUserId = BaseContext.getCurrentId();
        if(loginUserId==null){
            throw new LoginException("请先登录");
        }
        Calendar calendar = calendarMapper.getCalendarById(calendarId);
        if(calendar == null || calendar.getStatus().equals(CalendarStatusEnum.DELETED.getCode())){
            throw new CalendarException("该日程不存在");
        }
        Long userId = calendar.getUserId();
        if(!loginUserId.equals(userId)){
            throw new CalendarException("这条日程不是您的哦~");
        }
        Integer status = CalendarStatusEnum.COMPLETE.getCode();
        if(status == calendar.getStatus()){
            throw new CalendarException("该日程已完成");
        }

        Calendar tempCalendar =  new Calendar();
        tempCalendar.setId(calendarId);
        tempCalendar.setStatus(status);
        tempCalendar.setVersion(calendar.getVersion());
        Integer affectedRows = calendarMapper.updateSchedule(tempCalendar);
        if (affectedRows == 0) {
            throw new CalendarException("更新失败，请重试");
        }
    }

}
