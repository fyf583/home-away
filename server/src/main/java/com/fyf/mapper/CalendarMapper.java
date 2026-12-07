package com.fyf.mapper;

import com.fyf.dto.CalendarDTO;
import com.fyf.entity.Calendar;
import com.fyf.entity.CalendarComment;
import com.fyf.vo.ScheduleCountVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface CalendarMapper {
    List<CalendarDTO> selectScheduleByDate(String date,LocalDateTime cursorValue,Long cursorId,Integer pageSize);

    void insertSchedule(Calendar calendar);

    @Update("update calendar set status=#{status} where id=#{id} and version=#{version}")
    Integer deleteSchedule(Calendar calendar);

    @Select("select date,count(*) as count from calendar where status in (1,2) and date like concat(#{date},'-%') group by date")
    List<ScheduleCountVO> selectScheduleByMonth(String date);

    Integer insertComment(CalendarComment calendarComment);

    List<CalendarComment> getComments(Long calendarId,Integer status, LocalDateTime cursorValue,Long cursorId, Integer pageSize);

    CalendarComment getCommentById(Long id);

    Integer updateComment(CalendarComment calendarComment);

    @Select("select id,calendar_id as calendarId,user_id as userId,comment,status,create_time as createTime from calendar_comment where id=#{id}")
    CalendarComment getCalendarCommentById(Long id);

    Integer updateSchedule(Calendar calendar);

    @Select("select id,user_id as userId,date,schedule,status,version,create_time as createTime from calendar where id=#{id}")
    Calendar getCalendarById(Long id);

    @Select("select count(*) as commentCount from calendar_comment where calendar_id=#{calendarId} and status=1")
    Long getCommentCountByCalendarId(Long calendarId);

    List<CalendarDTO> getUserCalendars(Long userId, String cursorValue,Integer pageSize);
}
