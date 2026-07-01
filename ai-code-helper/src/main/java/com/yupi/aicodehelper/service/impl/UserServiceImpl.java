package com.yupi.aicodehelper.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.aicodehelper.entity.User;
import com.yupi.aicodehelper.mapper.UserMapper;
import com.yupi.aicodehelper.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 用户服务实现类
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Autowired
    private UserMapper userMapper;

  @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Override
    public Optional<User> getByUsername(String username) {
        return Optional.ofNullable(userMapper.selectByUsername(username));
    }

    @Override
    public User register(String username, String password, String nickname) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname != null ? nickname : username);
        user.setRole(0);
        user.setStatus(1);
        save(user);
        return user;
    }

    @Override
    public boolean validateLogin(String username, String password) {
        User user = userMapper.selectByUsername(username);
        if (user == null || user.getStatus() == 0) {
            return false; // 用户不存在或禁用
        }
        // 校验加密密码
        return passwordEncoder.matches(password, user.getPassword());
    }

    @Override
    public boolean updateLastLoginTime(Long userId) {
        User user = new User();
        user.setId(userId);
        user.setLastLoginTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        return updateById(user);
    }
}