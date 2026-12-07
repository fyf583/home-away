package com.fyf.service.impl;

import com.fyf.dto.VoteDTO;
import com.fyf.exception.VoteException;
import com.fyf.service.VoteService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class VoteServiceImpl implements VoteService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    private DefaultRedisScript<Long> voteScript;

    // 项目启动时加载外部lua脚本，只执行一次
    @PostConstruct
    public void loadVoteLuaScript() {
        voteScript = new DefaultRedisScript<>();
        voteScript.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/Vote.lua")));
        voteScript.setResultType(Long.class);
    }

    @Override
    public void vote(VoteDTO voteDTO) {
        String userId = String.valueOf(voteDTO.getUserId());
        String voteVal = voteDTO.getVoted().toString();

        List<String> keys = List.of("vote:user", "vote:counter:true", "vote:counter:false");
        Object result = stringRedisTemplate.execute(voteScript, keys, userId, voteVal);

        if(Long.valueOf(0).equals(result)){
            throw new VoteException("您已投票,请勿重复投~");
        }
    }

    @Override
    public Boolean getWinner() {
        Long trueCnt = Optional.ofNullable(stringRedisTemplate.opsForValue().get("vote:counter:true")).map(Long::valueOf).orElse(0L);
        Long falseCnt = Optional.ofNullable(stringRedisTemplate.opsForValue().get("vote:counter:false")).map(Long::valueOf).orElse(0L);
        if(falseCnt > trueCnt) return false;
        else if(trueCnt > falseCnt) return true;
        return null;
    }
}
