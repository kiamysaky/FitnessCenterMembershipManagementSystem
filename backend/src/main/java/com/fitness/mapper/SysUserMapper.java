package com.fitness.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fitness.entity.SysUser;
import org.apache.ibatis.annotations.Select;

public interface SysUserMapper extends BaseMapper<SysUser> {
    @Select("SELECT id FROM coach_profile WHERE user_id = #{userId}")
    Long findCoachId(long userId);

    @Select("SELECT EXISTS(SELECT 1 FROM coach_profile WHERE id = #{coachId})")
    boolean coachExists(long coachId);

    @Select("SELECT u.real_name FROM coach_profile c JOIN sys_user u ON u.id = c.user_id WHERE c.id = #{coachId}")
    String findCoachName(long coachId);

}
