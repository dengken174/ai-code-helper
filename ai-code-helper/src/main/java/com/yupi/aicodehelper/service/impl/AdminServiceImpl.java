// com/yupi/aicodehelper/service/impl/AdminServiceImpl.java
package com.yupi.aicodehelper.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yupi.aicodehelper.common.PageResult;
import com.yupi.aicodehelper.entity.ChatMessage;
import com.yupi.aicodehelper.mapper.ChatMessageMapper;
import com.yupi.aicodehelper.service.AdminService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AdminServiceImpl implements AdminService {

    @Resource
    private ChatMessageMapper chatMessageMapper;

    /**
     * 管理员统计数据
     */
    @Override
    public Map<String, Long> getAdminStats() {
        Map<String, Long> stats = new HashMap<>();

        // 总会话数
        stats.put("totalChats", chatMessageMapper.countDistinctSessionId());

        // 活跃用户数
        stats.put("activeUsers", chatMessageMapper.countDistinctUserId());

        // 今日对话数
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        long todayChats = chatMessageMapper.selectCount(
                new LambdaQueryWrapper<ChatMessage>()
                        .ge(ChatMessage::getCreateTime, todayStart)
        );
        stats.put("todayChats", todayChats);

        return stats;
    }

    /**
     * 管理员分页查看会话列表
     */
    @Override
    public PageResult<Map<String, Object>> getChatPage(Integer page, Integer size) {

        int offset = (page - 1) * size;

        // 分页数据
        List<Map<String, Object>> records =
                chatMessageMapper.selectSessionLastMessage(offset, size);

        // 总数
        long total = chatMessageMapper.countDistinctSessionId();

        PageResult<Map<String, Object>> result = new PageResult<>();
        result.setRecords(records);
        result.setTotal(total);
        result.setSize(size);
        result.setCurrent(page.longValue());
        result.setPages((total + size - 1) / size);

        return result;
    }
}
