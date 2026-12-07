package com.fyf.controller;

import com.fyf.dto.VoteDTO;
import com.fyf.result.Result;
import com.fyf.service.VoteService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@Slf4j
@RequestMapping("/vote")
public class VoteController {
    @Autowired
    private VoteService voteService;

    @PostMapping
    public Result<Void> vote(@RequestBody VoteDTO voteDTO) {
        voteService.vote(voteDTO);
        return Result.success();
    }

    @GetMapping
    public Result<Boolean> getWinner(){
        Boolean winner = voteService.getWinner();
        return Result.success(winner);
    }

}
