package com.rideplatform.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rideplatform.common.exception.BusinessException;
import com.rideplatform.user.dto.CurrentUserResponse;
import com.rideplatform.user.dto.LoginRequest;
import com.rideplatform.user.dto.LoginResponse;
import com.rideplatform.user.entity.AppUser;
import com.rideplatform.user.mapper.AppUserMapper;
import com.rideplatform.user.security.AuthenticatedUser;
import com.rideplatform.user.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuthService {

    private final AppUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AppUserMapper userMapper, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        AppUser user = userMapper.selectOne(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getPhone, request.phone())
                .last("LIMIT 1"));

        if (user == null || !"ACTIVE".equals(user.getStatus())
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, 40101, "手机号或密码错误");
        }

        List<String> roles = userMapper.findRoleCodesByUserId(user.getId());
        CurrentUserResponse currentUser = new CurrentUserResponse(
                user.getId(),
                user.getPhone(),
                user.getDisplayName(),
                roles
        );

        return new LoginResponse(
                jwtService.createToken(currentUser),
                jwtService.getExpirationSeconds(),
                currentUser
        );
    }

    public CurrentUserResponse currentUser(AuthenticatedUser principal) {
        return new CurrentUserResponse(
                principal.id(),
                principal.phone(),
                principal.displayName(),
                principal.roles()
        );
    }
}

