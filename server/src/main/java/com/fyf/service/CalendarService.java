package com.fyf.service;

import com.fyf.dto.CalendarCommentDTO;
import com.fyf.dto.CalendarCommentPageDTO;
import com.fyf.dto.CalendarDTO;
import com.fyf.dto.CalendarPageDTO;
import com.fyf.entity.CalendarComment;
import com.fyf.vo.CalendarVO;
import com.fyf.vo.CursorPageVO;
import com.fyf.vo.ScheduleCountVO;

import java.util.List;

public interface CalendarService {
    CursorPageVO<CalendarVO> getSchedule(String date, CalendarPageDTO calendarPageDTO);

    void addSchedule(CalendarDTO calendarDTO);

    void deleteSchedule(CalendarDTO calendarDTO);

    List<ScheduleCountVO> monthSchedule(String year, String month);

    void addComment(CalendarCommentDTO calendarCommentDTO);

    CursorPageVO<CalendarCommentDTO> getComments(Long calendarId,CalendarCommentPageDTO calendarCommentPageDTO);

    void deleteComment(Long id);

    void updateComment(CalendarCommentDTO calendarCommentDTO);

    void updateSchedule(CalendarDTO calendarDTO);

    void completeSchedule(Long calendarId);
}
