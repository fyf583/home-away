package com.fyf.controller;

import com.fyf.dto.CaptchaDTO;
import com.fyf.dto.LoginDTO;
import com.fyf.dto.LoginRespDTO;
import com.fyf.dto.RegisterDTO;
import com.fyf.result.Result;
import com.fyf.service.LoginService;
import com.fyf.utils.CaptchaUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/auth")
@Slf4j
public class LoginController {
    @Autowired
    private LoginService loginService;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @PostMapping("/login")
    public Result<LoginRespDTO> login(@RequestBody LoginDTO loginDTO) {
        LoginRespDTO loginRespDTO = loginService.login(loginDTO);
        return Result.success(loginRespDTO);
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        loginService.logout();
        return Result.success();
    }

    @PostMapping("/register")
    public Result<Void> register(@RequestBody RegisterDTO registerDTO){
        loginService.register(registerDTO);
        return Result.success();
    }

    @GetMapping("/captcha")
    public Result<CaptchaDTO> captcha(){
        String captchaKey = CaptchaUtil.getCaptchaKey();
        String captcha = CaptchaUtil.get4NumCode();
        log.info("captchaKey:{}, captcha:{}", captchaKey, captcha);

        String redisKey = "captcha:" + captchaKey;
        stringRedisTemplate.opsForValue().set(redisKey, captcha,5, TimeUnit.MINUTES);

        CaptchaDTO dto = new CaptchaDTO();
        dto.setCaptchaKey(captchaKey);
        dto.setCaptcha(captcha);
        return Result.success(dto);
    }
}
