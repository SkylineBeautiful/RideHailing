package com.rideplatform.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rideplatform.user.entity.AppUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AppUserMapper extends BaseMapper<AppUser> {

    @Select("""
            SELECT r.code
            FROM app_role r
            JOIN app_user_role ur ON ur.role_id = r.id
            WHERE ur.user_id = #{userId}
            ORDER BY r.code
            """)
    List<String> findRoleCodesByUserId(@Param("userId") Long userId);
}

