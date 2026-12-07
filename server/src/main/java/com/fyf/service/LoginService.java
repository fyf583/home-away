package com.fyf.service;

import com.fyf.dto.LoginDTO;
import com.fyf.dto.LoginRespDTO;
import com.fyf.dto.RegisterDTO;

public interface LoginService {
    
    LoginRespDTO login(LoginDTO loginDTO);

    void logout();

    void register(RegisterDTO registerDTO);
}
