package com.fyf.service;

import com.fyf.dto.*;
import com.fyf.vo.BlackListVO;
import com.fyf.vo.CursorPageVO;
import com.fyf.vo.UserVO;

public interface MyService {
    UserVO getUser(Long userId);

    CursorPageVO<PostConciseDTO> getPosts(PostPageDTO postPageDTO);

    Boolean isBlack(Long userId);

    CursorPageVO<CalendarDTO> getCalendars(CalendarPageDTO calendarPageDTO);

    CursorPageVO<BlackListVO> getBlackList(BlackListPageDTO blackListPageDTO);

    void cancelBlack(Long blackId);
}
