package com.yupi.aicodehelper.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.aicodehelper.entity.User;

import java.util.Optional;

/**
 * 用户服务接口
 */
public interface UserService extends IService<User> {
    /**
     * 根据用户名查询用户
     */
    Optional<User> getByUsername(String username);

    /**
     * 用户注册
     */
    User register(String username, String password, String nickname);

    /**
     * 用户登录校验（账号+密码）
     */
    boolean validateLogin(String username, String password);

    /**
     * 更新用户最后登录时间
     */
    boolean updateLastLoginTime(Long userId);
}