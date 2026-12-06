package com.rideplatform.user.security;

import com.rideplatform.common.exception.BusinessException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.HandlerInterceptor;

public class RoleInterceptor implements HandlerInterceptor {

    private final String requiredRole;

    public RoleInterceptor(String requiredRole) {
        this.requiredRole = requiredRole;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        Object value = request.getAttribute(JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        if (!(value instanceof AuthenticatedUser user) || !user.roles().contains(requiredRole)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, 40301, "当前账号无权访问该角色工作区");
        }
        return true;
    }
}

