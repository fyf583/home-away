package com.fyf.controller;

import com.fyf.dto.LetterDTO;
import com.fyf.dto.LetterPageDTO;
import com.fyf.dto.UserBlackDTO;
import com.fyf.result.Result;
import com.fyf.service.BottleService;
import com.fyf.vo.CursorPageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/bottle")
@Slf4j
@CrossOrigin
public class BottleContorller {
    @Autowired
    private BottleService bottleService;

    @GetMapping
    public Result<LetterDTO> getLetter(){
        LetterDTO letter = bottleService.getLetter();
        return Result.success(letter);
    }

    @PostMapping
    public Result<Void> sendLetter(@RequestBody LetterDTO letterDTO){
        bottleService.send(letterDTO);
        return Result.success();
    }

    @PostMapping("/reply")
    public Result<Void> replyLetter(@RequestBody LetterDTO letterDTO){
        bottleService.reply(letterDTO);
        return Result.success();
    }

    @GetMapping("/getReplys")
    public Result<CursorPageVO<LetterDTO>> getReplys(LetterDTO letterDTO,LetterPageDTO letterPageDTO){
        CursorPageVO<LetterDTO> replys = bottleService.getReplys(letterDTO,letterPageDTO);
        return Result.success(replys);
    }

    @GetMapping("/myReplys")
    public Result<CursorPageVO<LetterDTO>> myReplys(LetterPageDTO letterPageDTO){
        CursorPageVO<LetterDTO> replys = bottleService.myReplys(letterPageDTO);
        return Result.success(replys);
    }

    @PostMapping("/black")
    public Result<Void> addBlack(@RequestBody UserBlackDTO userBlacklistDTO){
        bottleService.addBlack(userBlacklistDTO);
        return Result.success();
    }

    @GetMapping("/getAll")
    public Result<CursorPageVO<LetterDTO>> getAll(LetterPageDTO letterPageDTO){
        CursorPageVO<LetterDTO> letterList = bottleService.getAll(letterPageDTO);
        return Result.success(letterList);
    }

}
