package com.rideplatform.user.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rideplatform.user.entity.AppRole;
import com.rideplatform.user.entity.AppUser;
import com.rideplatform.user.mapper.AppRoleMapper;
import com.rideplatform.user.mapper.AppUserMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@Order(1)
public class DataInitializer implements CommandLineRunner {

    private final AppRoleMapper roleMapper;
    private final AppUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(AppRoleMapper roleMapper, AppUserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.roleMapper = roleMapper;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        ensureRole("PASSENGER", "乘客");
        ensureRole("DRIVER", "司机");
        ensureRole("ADMIN", "管理员");

        ensureUser("13800000001", "乘客小林", "PASSENGER");
        ensureUser("13800000002", "司机老周", "DRIVER");
        ensureUser("13800000003", "司机陈师傅", "DRIVER");
        ensureUser("13800000004", "司机李师傅", "DRIVER");
        ensureUser("13800000005", "司机王师傅", "DRIVER");
        ensureUser("13800000006", "司机赵师傅", "DRIVER");
        ensureUser("13800000007", "北京司机王师傅", "DRIVER");
        ensureUser("13800000008", "北京司机李师傅", "DRIVER");
        ensureUser("13800000009", "广州司机陈师傅", "DRIVER");
        ensureUser("13800000010", "广州司机周师傅", "DRIVER");
        ensureUser("13800000011", "深圳司机刘师傅", "DRIVER");
        ensureUser("13800000012", "深圳司机赵师傅", "DRIVER");
        ensureUser("13800000000", "运营管理员", "ADMIN");
    }

    private void ensureRole(String code, String name) {
        if (roleMapper.findIdByCode(code) == null) {
            AppRole role = new AppRole();
            role.setCode(code);
            role.setName(name);
            roleMapper.insert(role);
        }
    }

    private void ensureUser(String phone, String displayName, String roleCode) {
        AppUser existing = userMapper.selectOne(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getPhone, phone)
                .last("LIMIT 1"));
        if (existing != null) {
            return;
        }

        AppUser user = new AppUser();
        LocalDateTime now = LocalDateTime.now();
        user.setPhone(phone);
        user.setDisplayName(displayName);
        user.setPasswordHash(passwordEncoder.encode("123456"));
        user.setStatus("ACTIVE");
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userMapper.insert(user);
        roleMapper.bindUserRole(user.getId(), roleMapper.findIdByCode(roleCode));
    }
}
