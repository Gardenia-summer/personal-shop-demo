package com.personalshop.service.impl;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.personalshop.dto.LoginRequest;
import com.personalshop.dto.RegisterRequest;
import com.personalshop.entity.User;
import com.personalshop.enums.UserRole;
import com.personalshop.enums.UserStatus;
import com.personalshop.exception.BusinessException;
import com.personalshop.mapper.UserMapper;
import com.personalshop.security.JwtService;
import com.personalshop.security.UserPrincipal;
import com.personalshop.service.AuthService;
import com.personalshop.util.SecurityUtils;
import com.personalshop.vo.LoginVO;
import com.personalshop.vo.UserInfoVO;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthServiceImpl(
            UserMapper userMapper,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Override
    @Transactional
    public UserInfoVO register(RegisterRequest request) {
        String username = request.username().trim();
        String email = normalizeNullable(request.email());
        String phone = normalizeNullable(request.phone());

        ensureUnique(username, email, phone);

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.USER.name());
        user.setStatus(UserStatus.ENABLE.name());
        user.setDeleted(0);

        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户名、邮箱或手机号已被使用");
        }

        return toUserInfo(user);
    }

    @Override
    public LoginVO login(LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.username().trim(),
                            request.password()
                    )
            );
            UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
            User user = getActiveUser(principal.getId());
            String token = jwtService.generateToken(principal);

            return new LoginVO(
                    token,
                    "Bearer",
                    jwtService.getExpirationSeconds(),
                    toUserInfo(user)
            );
        } catch (DisabledException exception) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "账号已被禁用");
        } catch (AuthenticationException exception) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
    }

    @Override
    public UserInfoVO getCurrentUser() {
        return toUserInfo(getActiveUser(SecurityUtils.getCurrentUserId()));
    }

    private void ensureUnique(String username, String email, String phone) {
        if (userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, username)) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户名已存在");
        }

        if (email != null && userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getEmail, email)) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "邮箱已被使用");
        }

        if (phone != null && userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getPhone, phone)) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "手机号已被使用");
        }
    }

    private User getActiveUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null || !UserStatus.ENABLE.name().equals(user.getStatus())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "当前用户不存在或已被禁用");
        }
        return user;
    }

    private String normalizeNullable(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private UserInfoVO toUserInfo(User user) {
        return new UserInfoVO(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getPhone(),
                user.getRole()
        );
    }
}
