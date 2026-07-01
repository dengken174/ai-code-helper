package com.yupi.aicodehelper.utils;


import com.yupi.aicodehelper.entity.User;
import org.springframework.stereotype.Component;

@Component
//threadlocal存储用户信息
public class UserHolder {
    private static ThreadLocal<User> userHolder = new ThreadLocal<>();

    /**
     * 获取用户信息
     * @return
     */
    public static User getUser() {
        return userHolder.get();
    }
    /**
     * 保存用户信息
     * @param user
     */
    public static void setUser(User user) {
        userHolder.set(user);
    }
    /**
     * 删除用户信息
     */
    public static void removeUser() {
        userHolder.remove();
    }
}