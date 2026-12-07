package com.fyf.controller;

import com.fyf.dto.*;
import com.fyf.result.Result;
import com.fyf.service.MyService;
import com.fyf.service.PostService;
import com.fyf.vo.BlackListVO;
import com.fyf.vo.CursorPageVO;
import com.fyf.vo.UserVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@Slf4j
@RequestMapping("/my")
public class MyController {
    @Autowired
    private MyService myService;
    @Autowired
    private PostService postService;

    @GetMapping("/user/{userId}")
    public Result<UserVO> getUser(@PathVariable Long userId){
        UserVO user = myService.getUser(userId);
        return Result.success(user);
    }

    @GetMapping("/isBlack/{userId}")
    public Result<Boolean> isBlack(@PathVariable Long userId){
        Boolean isBlack = myService.isBlack(userId);
        return Result.success(isBlack);
    }

    @GetMapping("/post")
    public Result<CursorPageVO<PostConciseDTO>> getPosts(PostPageDTO postPageDTO){
        CursorPageVO<PostConciseDTO> posts = myService.getPosts(postPageDTO);
        return Result.success(posts);
    }

    @GetMapping("/calendar")
    public Result<CursorPageVO<CalendarDTO>> getCalendar(CalendarPageDTO calendarPageDTO){
        CursorPageVO<CalendarDTO> calendars = myService.getCalendars(calendarPageDTO);
        return Result.success(calendars);
    }

    @GetMapping("/like")
    public Result<CursorPageVO<PostConciseDTO>> likes(PostPageDTO postPageDTO){
        CursorPageVO<PostConciseDTO> likes = postService.likes(postPageDTO);
        return Result.success(likes);
    }

    @GetMapping("/detail")
    public Result<PostDTO> getDetail(@RequestParam("postId") Long postId){
        PostDTO post = postService.getPostDetail(postId);
        return Result.success(post);
    }

    @PostMapping("/black")
    public Result<Void> blackPost(@RequestBody UserBlackDTO userBlacklistDTO) {
        postService.black(userBlacklistDTO);
        return Result.success();
    }

    @GetMapping("/black")
    public Result<CursorPageVO<BlackListVO>> getBlackList(BlackListPageDTO blackListPageDTO){
        CursorPageVO<BlackListVO> list = myService.getBlackList(blackListPageDTO);
        return Result.success(list);
    }

    @PostMapping("/cancelblack")
    public Result<Void> cancelBlack(@RequestParam("id") Long id){
        myService.cancelBlack(id);
        return Result.success();
    }

}
