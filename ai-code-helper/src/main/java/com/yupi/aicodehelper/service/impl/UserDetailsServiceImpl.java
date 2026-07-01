package com.yupi.aicodehelper.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yupi.aicodehelper.entity.User;
import com.yupi.aicodehelper.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * 适配 t_user 表的 UserDetailsService 实现
 */
@Service // 必须注册为Spring Bean，否则无法被自动注入
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder; // 密码加密器（后续配置）

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 1. 根据用户名查询用户（适配 t_user 表的 username 字段）
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(queryWrapper);

        // 2. 用户不存在则抛出异常
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在：" + username);
        }

        // 3. 校验用户状态（0-禁用，1-正常）
        if (user.getStatus() == 0) {
            throw new UsernameNotFoundException("用户已被禁用：" + username);
        }

        // 4. 转换角色为 Spring Security 权限（0-普通用户，1-管理员）
        SimpleGrantedAuthority authority;
        if (user.getRole() == 1) {
            authority = new SimpleGrantedAuthority("ROLE_ADMIN"); // 管理员角色
        } else {
            authority = new SimpleGrantedAuthority("ROLE_USER"); // 普通用户角色
        }

        // 5. 构建 UserDetails（适配 Spring Security 认证）
        return new org.springframework.security.core.userdetails.User(
                user.getUsername(), // 登录账号
                user.getPassword(), // 加密后的密码（需确保数据库中是BCrypt加密后的）
                user.getStatus() == 1, // 是否启用（1-正常，0-禁用）
                true, // 账号是否未过期（默认true）
                true, // 凭证是否未过期（默认true）
                true, // 账号是否未锁定（默认true）
                Collections.singletonList(authority) // 用户权限列表
        );
    }
}