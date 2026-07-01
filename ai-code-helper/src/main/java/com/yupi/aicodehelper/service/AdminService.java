// com/yupi/aicodehelper/service/AdminService.java
package com.yupi.aicodehelper.service;

import com.yupi.aicodehelper.common.PageResult;

import java.util.Map;

public interface AdminService {
    /**
     * 获取管理员统计数据
     */
    Map<String, Long> getAdminStats();

    /**
     * 分页获取对话历史（返回Map适配前端）
     */
    PageResult<Map<String, Object>> getChatPage(Integer page, Integer size);
}