package com.fyf.controller;

import com.fyf.dto.*;
import com.fyf.result.Result;
import com.fyf.service.PostService;
import com.fyf.vo.CommentVO;
import com.fyf.vo.CursorPageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.*;

@RestController
@Slf4j
@RequestMapping("/post")
public class PostController {
    @Autowired
    private PostService postService;

    @GetMapping
    public Result<CursorPageVO<PostConciseDTO>> getPosts(@ModelAttribute PostSelectDTO selectDTO) {
        CursorPageVO<PostConciseDTO> pageVO =  postService.getPostsList(selectDTO);
        return Result.success(pageVO);
    }

    @GetMapping("/detail")
    public Result<PostDTO> getPostDetail(@RequestParam Long postId) {
        PostDTO postDTO = postService.getPostDetail(postId);
        return Result.success(postDTO);
    }

    @GetMapping("/comment")
    public Result<CursorPageVO<CommentVO>> getComments(CommentPageDTO commentPageDTO) {
        CursorPageVO<CommentVO> comments = postService.getComments(commentPageDTO);
        return Result.success(comments);
    }

    @PostMapping("/send")
    public Result<Void> sendPost(@RequestBody PostDTO postDTO) {
        postService.sendPost(postDTO);
        return Result.success();
    }

    @PostMapping("/comment")
    public Result<Void> sendComment(@RequestBody CommentDTO comment) {
        postService.sendComment(comment);
        return Result.success();
    }

    @PostMapping("/black")
    public Result<Void> blackPost(@RequestBody UserBlackDTO userBlacklistDTO) {
        postService.black(userBlacklistDTO);
        return Result.success();
    }

    @PatchMapping("/like")
    public Result<Void> likePost(@RequestBody LikeDTO likeDTO) {
        postService.likePost(likeDTO);
        return Result.success();
    }

    @PutMapping("/edit")
    public Result<Void> editPost(@RequestBody PostEditDTO postEditDTO) {
        postService.editPost(postEditDTO);
        return Result.success();
    }

    @GetMapping("/check")
    public Result<Boolean> isAuthor(@RequestParam Long postId) {
        Boolean isAuthor = postService.isAuthor(postId);
        return Result.success(isAuthor);
    }

    @DeleteMapping("/delete/{postId}")
    public Result<Void> deletePost(@PathVariable Long postId) {
        postService.deletePost(postId);
        return Result.success();
    }

    @PostMapping("/draft")
    public Result<Void> draftPost(@RequestBody PostDTO postDTO) {
        postService.draft(postDTO);
        return Result.success();
    }

    @GetMapping("/myDraft")
    public Result<CursorPageVO<PostConciseDTO>> getDrafts(DraftPageDTO draftPageDTO) {
        CursorPageVO<PostConciseDTO> pageVO =  postService.getDraftsList(draftPageDTO);
        return Result.success(pageVO);
    }

    @PatchMapping("/submit/{postId}")
    public Result<Void> submitPost(@PathVariable Long postId) {
        postService.submitPost(postId);
        return Result.success();
    }

    @PostMapping("/draft/{postId}")
    public Result<Void> setDraft(@PathVariable Long postId) {
        postService.setDraft(postId);
        return Result.success();
    }

    @GetMapping("/search")
    public Result<CursorPageVO<Map<String,Object>>> searchPost(@RequestParam(required = false) String keyword, @RequestParam(defaultValue = "10") int pageSize,
                                                               @RequestParam(required = false) Object cursorValue, @RequestParam(required = false) Long cursorId){
        CursorPageVO<Map<String,Object>> pageVO = postService.searchPost(keyword, pageSize, cursorValue, cursorId);
        return Result.success(pageVO);
    }



}
