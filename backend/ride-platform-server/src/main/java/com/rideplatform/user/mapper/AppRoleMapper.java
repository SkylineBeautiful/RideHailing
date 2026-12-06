package com.rideplatform.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rideplatform.user.entity.AppRole;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AppRoleMapper extends BaseMapper<AppRole> {

    @Select("SELECT id FROM app_role WHERE code = #{code}")
    Long findIdByCode(@Param("code") String code);

    @Insert("INSERT INTO app_user_role(user_id, role_id) VALUES(#{userId}, #{roleId})")
    int bindUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);
}

