package com.rideplatform.user.config;

import com.rideplatform.user.security.JwtAuthInterceptor;
import com.rideplatform.user.security.RoleInterceptor;
import com.rideplatform.map.config.AmapProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties({JwtProperties.class, AmapProperties.class})
public class AuthConfig implements WebMvcConfigurer {

    private final JwtAuthInterceptor jwtAuthInterceptor;

    public AuthConfig(JwtAuthInterceptor jwtAuthInterceptor) {
        this.jwtAuthInterceptor = jwtAuthInterceptor;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtAuthInterceptor)
                .addPathPatterns("/api/auth/me", "/api/passenger/**", "/api/driver/**", "/api/admin/**");

        registry.addInterceptor(new RoleInterceptor("PASSENGER"))
                .addPathPatterns("/api/passenger/**");
        registry.addInterceptor(new RoleInterceptor("DRIVER"))
                .addPathPatterns("/api/driver/**");
        registry.addInterceptor(new RoleInterceptor("ADMIN"))
                .addPathPatterns("/api/admin/**");
    }
}

