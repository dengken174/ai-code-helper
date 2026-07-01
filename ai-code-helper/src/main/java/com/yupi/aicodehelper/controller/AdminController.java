// com/yupi/aicodehelper/controller/AdminController.java
package com.yupi.aicodehelper.controller;

import com.yupi.aicodehelper.ai.model.Result;

import com.yupi.aicodehelper.common.PageResult;

import com.yupi.aicodehelper.service.AdminService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理员核心接口（适配t_chat_message表）
 */
@RestController
@RequestMapping("/admin")

public class AdminController {

    @Resource
    private AdminService adminService;

    /**
     * 获取管理员统计数据（总对话数、活跃用户、今日对话）
     */
    @GetMapping("/stats")
    public Result<Map<String, Long>> getAdminStats() {
        Map<String, Long> stats = adminService.getAdminStats();
        return Result.success(stats);
    }

    /**
     * 分页获取对话历史
     */
    @GetMapping("/chats/page")
    public Result<PageResult<Map<String, Object>>> getChatPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult<Map<String, Object>> chatPage = adminService.getChatPage(page, size);
        return Result.success(chatPage);
    }
}