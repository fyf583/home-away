package com.fyf.service.impl;

import com.fyf.dto.LoginDTO;
import com.fyf.dto.LoginRespDTO;
import com.fyf.dto.RegisterDTO;
import com.fyf.entity.User;
import com.fyf.enumeration.UserStatusEnum;
import com.fyf.exception.LoginException;
import com.fyf.exception.RegisterException;
import com.fyf.mapper.UserMapper;
import com.fyf.service.LoginService;
import com.fyf.utils.JwtUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;


@Service
public class LoginServiceImpl implements LoginService {
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    public LoginRespDTO login(LoginDTO loginDTO) {
        if (loginDTO.getUsername() == null || loginDTO.getUsername().isBlank()) {
            throw new LoginException("账号不能为空");
        }
        if (loginDTO.getPassword() == null || loginDTO.getPassword().isBlank()) {
            throw new LoginException("密码不能为空");
        }
        if (loginDTO.getCaptchaKey() == null || loginDTO.getCaptchaKey().isBlank()) {
            throw new LoginException("验证码已失效，请刷新");
        }
        if (loginDTO.getCaptcha() == null || loginDTO.getCaptcha().isBlank()) {
            throw new LoginException("请输入验证码");
        }

        String redisCaptcha = "captcha:" + loginDTO.getCaptchaKey();
        String correctCaptcha = stringRedisTemplate.opsForValue().get(redisCaptcha);
        stringRedisTemplate.delete(redisCaptcha);
        if(correctCaptcha == null || !correctCaptcha.equalsIgnoreCase(loginDTO.getCaptcha())) {
            throw new LoginException("验证码错误或已过期");
        }

        String username = loginDTO.getUsername();
        User user= userMapper.selectByUsername(username);
        if(user == null) {
            throw new LoginException("该用户不存在");
        }

        if(!(loginDTO.getPassword().equals(user.getPassword()))) {
            throw new LoginException("密码错误");
        }

        int status = user.getStatus();
        if(status == UserStatusEnum.LOCKED.getCode()){
            throw new LoginException("账号被锁定，请联系客服");
        }

        LoginRespDTO loginRespDTO = new LoginRespDTO();
        loginRespDTO.setUserId(user.getId());
        loginRespDTO.setNickname(user.getNickname());
        loginRespDTO.setAvatar(user.getAvatar());
        loginRespDTO.setUsername(user.getUsername());
        loginRespDTO.setToken(JwtUtil.createToken(user.getId()));
        loginRespDTO.setRefreshToken(JwtUtil.refreshToken(user.getId()));
        loginRespDTO.setExpireTime(JwtUtil.getExpireTime());

        return loginRespDTO;
    }


    public void logout() {

    }

    public void register(RegisterDTO registerDTO) {
        if (registerDTO.getUsername() == null || registerDTO.getUsername().isBlank()) {
            throw new RegisterException("用户名不能为空");
        }
        if (registerDTO.getPassword() == null || registerDTO.getPassword().isBlank()) {
            throw new RegisterException("密码不能为空");
        }
        if (registerDTO.getConfirmPassword() == null || registerDTO.getConfirmPassword().isBlank()) {
            throw new RegisterException("请确认密码");
        }
        if (registerDTO.getCaptchaKey() == null || registerDTO.getCaptchaKey().isBlank()) {
            throw new RegisterException("验证码已失效，请刷新");
        }
        if (registerDTO.getCaptcha() == null || registerDTO.getCaptcha().isBlank()) {
            throw new RegisterException("请输入验证码");
        }

        String redisCaptcha = "captcha:" + registerDTO.getCaptchaKey();
        String correctCaptcha = stringRedisTemplate.opsForValue().get(redisCaptcha);
        stringRedisTemplate.delete(redisCaptcha);
        if(correctCaptcha == null || !correctCaptcha.equalsIgnoreCase(registerDTO.getCaptcha())) {
            throw new RegisterException("验证码错误或已过期");
        }

        if(!registerDTO.getPassword().equals(registerDTO.getConfirmPassword())){
            throw new RegisterException("输入的两次密码不同");
        }

        User user = userMapper.selectByUsername(registerDTO.getUsername());
        if(user != null) {
            throw new RegisterException("该用户名已有人注册");
        }

        String phone = registerDTO.getPhone();
        if (phone != null && !phone.isBlank()) {
            User existPhoneUser = userMapper.selectByPhone(phone);
            if (existPhoneUser != null) {
                throw new RegisterException("该电话已注册过账号");
            }
        }

        User registerUser = new User();
        BeanUtils.copyProperties(registerDTO,registerUser);
        userMapper.insert(registerUser);
    }
}
