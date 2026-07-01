package com.yupi.aicodehelper.controller;

import com.yupi.aicodehelper.ai.model.Result;
import com.yupi.aicodehelper.entity.User;

import com.yupi.aicodehelper.service.UserService;
import com.yupi.aicodehelper.utils.JwtTokenUtil;
import com.yupi.aicodehelper.utils.UserHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 用户控制器，处理用户相关请求
 */
@RestController
@RequestMapping("/user")
@Slf4j
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @Autowired
    private UserDetailsService userDetailsService;

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public Result<Map<String, Object>> register(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam(required = false) String nickname) {
        // 检查用户名是否已存在
        if (userService.getByUsername(username).isPresent()) {
            return Result.fail("用户名已存在");
        }
        User user = userService.register(username, password, nickname);
        String token = jwtTokenUtil.generateToken(userDetailsService.loadUserByUsername(username));
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("isAdmin", false);
        return Result.success(data, "注册成功");
    }

    /**
     * 用户登录接口
     * @param username 用户名
     * @param password 密码
     * @return 登录结果
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(
            @RequestParam String username,
            @RequestParam String password) {
log.info("开始登录流程");
        // 1. 验证登录信息
        if (!userService.validateLogin(username, password)) {
            return Result.fail("用户名或密码错误");
        }

        // 2. 获取用户信息
        Optional<User> userOptional = userService.getByUsername(username);
        if (!userOptional.isPresent()) {
            return Result.fail("用户不存在");
        }
        User user = userOptional.get();

        // 3. 更新最后登录时间
        userService.updateLastLoginTime(user.getId());

        // 4. 生成JWT令牌
        String token = jwtTokenUtil.generateToken(userDetailsService.loadUserByUsername(username));

        // 5. 存入ThreadLocal
        UserHolder.setUser(user);

        // 6. 构建返回结果
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("isAdmin", user.getRole() == 1); // 添加管理员标识

        return Result.success(data, "登录成功");
    }

    /**
     * 获取当前登录用户信息
     * @return 用户信息
     */
    @GetMapping("/info")
    public Result<Map<String, Object>> getUserInfo() {
        // 从ThreadLocal获取当前用户，无需再通过token查询
        User currentUser = UserHolder.getUser();
        if (currentUser == null) {
            return Result.fail("未登录");
        }

        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("username", currentUser.getUsername());
        userInfo.put("role", currentUser.getRole() == 1 ? "ADMIN" : "USER");
        userInfo.put("avatar", currentUser.getAvatar());

        return Result.success(userInfo,"获取用户信息成功");
    }

    /**
     * 用户登出接口
     * @return 登出结果
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        // 清除ThreadLocal中的用户信息
        UserHolder.removeUser();
        log.info("用户登出成功");
        return Result.success(null, "登出成功");
    }
}