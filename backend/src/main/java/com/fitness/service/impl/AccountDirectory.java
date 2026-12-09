package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.exception.BusinessException;
import com.fitness.entity.SysUser;
import com.fitness.mapper.SysUserMapper;
import org.springframework.stereotype.Component;

/** 统一检查注册、建档和资料编辑的手机号占用规则。 */
@Component
public class AccountDirectory {
    private final SysUserMapper users;

    public AccountDirectory(SysUserMapper users) {
        this.users = users;
    }

    public void requireAvailablePhone(String phone, Long userId) {
        if (users.exists(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getPhone, phone)
                .ne(userId != null, SysUser::getId, userId))) {
            throw new BusinessException("手机号已被注册");
        }
    }
}
