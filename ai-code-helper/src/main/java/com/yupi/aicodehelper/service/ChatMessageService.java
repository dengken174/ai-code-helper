package com.yupi.aicodehelper.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.aicodehelper.entity.ChatMessage;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息服务接口
 */
public interface ChatMessageService extends IService<ChatMessage> {
    /**
     * 根据会话ID查询消息列表
     */
    List<ChatMessage> listBySessionId(Long sessionId);

    /**
     * 保存消息（同步Redis+MySQL）
     */
    boolean saveMessage(ChatMessage message);

    /**
     * 根据时间范围查询消息（日志收集用）
     */
    List<ChatMessage> listByCreateTimeBetween(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 批量更新脱敏内容
     */
    boolean batchUpdateCleanContent(List<ChatMessage> messageList);
}