package com.fyf.controller;

import com.fyf.dto.CalendarCommentDTO;
import com.fyf.dto.CalendarCommentPageDTO;
import com.fyf.dto.CalendarDTO;
import com.fyf.dto.CalendarPageDTO;
import com.fyf.result.Result;
import com.fyf.service.CalendarService;
import com.fyf.vo.CalendarVO;
import com.fyf.vo.CursorPageVO;
import com.fyf.vo.ScheduleCountVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Slf4j
@RequestMapping("/calendar")
public class CalendarController {
    @Autowired
    private CalendarService calendarService;

    @GetMapping
    public Result<List<ScheduleCountVO>> getAll(@RequestParam String year, @RequestParam String month) {
        List<ScheduleCountVO> list = calendarService.monthSchedule(year,month);
        return Result.success(list);
    }

    @GetMapping("/date")
    public Result<CursorPageVO<CalendarVO>> getSchedule(@RequestParam String date,
                                                        @RequestParam(required = false) String cursorValue,
                                                        @RequestParam Integer pageSize){
        CalendarPageDTO calendarPageDTO = new CalendarPageDTO();
        calendarPageDTO.setCursorValue(cursorValue);
        calendarPageDTO.setPageSize(pageSize);
        CursorPageVO cursorPageVO = calendarService.getSchedule(date,calendarPageDTO);
        return Result.success(cursorPageVO);
    }

    @PostMapping("/update")
    public Result<Void> updateSchedule(@RequestBody CalendarDTO calendarDTO){
        calendarService.updateSchedule(calendarDTO);
        return Result.success();
    }

    @PatchMapping("/complete")
    public Result<Void> completeSchedule(@RequestParam Long id){
        calendarService.completeSchedule(id);
        return Result.success();
    }

    @PostMapping
    public Result<Void> addSchedule(@RequestBody CalendarDTO calendarDTO){
        calendarService.addSchedule(calendarDTO);
        return Result.success();
    }

    @PostMapping("/delete")
    public Result<Void> deleteSchedule(@RequestBody CalendarDTO calendarDTO){
        calendarService.deleteSchedule(calendarDTO);
        return  Result.success();
    }

    @PostMapping("/comment")
    public Result<Void> addComment(@RequestBody CalendarCommentDTO  calendarCommentDTO){
        calendarService.addComment(calendarCommentDTO);
        return Result.success();
    }

    @GetMapping("/comment/{calendarId}")
    public Result<CursorPageVO<CalendarCommentDTO>> getComments(@PathVariable Long calendarId,
                                                                @RequestParam(required = false) String cursorValue,
                                                                @RequestParam Integer pageSize){
        CalendarCommentPageDTO dto = new CalendarCommentPageDTO();
        dto.setCursorValue(cursorValue);
        dto.setPageSize(pageSize);
        CursorPageVO<CalendarCommentDTO> comments = calendarService.getComments(calendarId,dto);
        return Result.success(comments);
    }

    @PutMapping("/comment/update")
    public Result<Void> updateComment(@RequestBody CalendarCommentDTO calendarCommentDTO){
        calendarService.updateComment(calendarCommentDTO);
        return Result.success();
    }

    @DeleteMapping("/comment/delete/{id}")
    public Result<Void> deleteComment(@PathVariable Long id){
        calendarService.deleteComment(id);
        return Result.success();
    }

}
