package com.yupi.aicodehelper.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.aicodehelper.entity.ChatSession;

import java.util.List;

/**
 * 会话服务接口
 */
public interface ChatSessionService extends IService<ChatSession> {
    /**
     * 根据用户ID查询会话列表
     */
    List<ChatSession> listByUserId(Long userId);

    /**
     * 创建新会话
     */
    Long createSession(Long userId, String sessionName);

    /**
     * 更新会话名称
     */
    boolean updateSessionName(Long sessionId, String newName);

    /**
     * 切换会话收藏状态
     */
    boolean toggleCollect(Long sessionId);
}