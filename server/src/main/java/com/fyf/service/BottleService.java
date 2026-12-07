package com.fyf.service;

import com.fyf.dto.LetterDTO;
import com.fyf.dto.LetterPageDTO;
import com.fyf.dto.UserBlackDTO;
import com.fyf.vo.CursorPageVO;

import java.util.List;

public interface BottleService {
    LetterDTO getLetter();

    void send(LetterDTO letterDTO);

    void reply(LetterDTO letterDTO);

    CursorPageVO<LetterDTO> getReplys(LetterDTO letterDTO,LetterPageDTO letterPageDTO);

    CursorPageVO<LetterDTO> myReplys(LetterPageDTO letterPageDTO);

    void addBlack(UserBlackDTO userBlacklistDTO);

    CursorPageVO<LetterDTO> getAll(LetterPageDTO  letterPageDTO);
}
