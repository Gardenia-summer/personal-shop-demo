package com.personalshop.service;

import com.personalshop.dto.LoginRequest;
import com.personalshop.dto.RegisterRequest;
import com.personalshop.vo.LoginVO;
import com.personalshop.vo.UserInfoVO;

public interface AuthService {

    UserInfoVO register(RegisterRequest request);

    LoginVO login(LoginRequest request);

    UserInfoVO getCurrentUser();
}
