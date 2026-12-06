package com.rideplatform.user.security;

import com.rideplatform.common.exception.BusinessException;
import io.jsonwebtoken.JwtException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtAuthInterceptor implements HandlerInterceptor {

    public static final String CURRENT_USER_ATTRIBUTE = "currentUser";
    private final JwtService jwtService;

    public JwtAuthInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, 40102, "请先登录");
        }

        try {
            AuthenticatedUser user = jwtService.parse(authorization.substring(7));
            request.setAttribute(CURRENT_USER_ATTRIBUTE, user);
            return true;
        } catch (JwtException | IllegalArgumentException exception) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, 40103, "登录已失效，请重新登录");
        }
    }
}

