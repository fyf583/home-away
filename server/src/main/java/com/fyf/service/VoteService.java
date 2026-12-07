package com.fyf.service;

import com.fyf.dto.VoteDTO;

public interface VoteService {
    void vote(VoteDTO voteDTO);

    Boolean getWinner();
}
