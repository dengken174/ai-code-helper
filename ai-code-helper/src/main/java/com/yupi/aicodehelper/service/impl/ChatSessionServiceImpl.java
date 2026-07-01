package com.yupi.aicodehelper.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.aicodehelper.entity.ChatSession;
import com.yupi.aicodehelper.mapper.ChatSessionMapper;
import com.yupi.aicodehelper.service.ChatSessionService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;


import java.util.List;

/**
 * 会话服务实现类
 */
@Service
public class ChatSessionServiceImpl extends ServiceImpl<ChatSessionMapper, ChatSession> implements ChatSessionService {

    @Resource
    private ChatSessionMapper chatSessionMapper;

    @Override
    public List<ChatSession> listByUserId(Long userId) {
        return chatSessionMapper.selectListByUserId(userId);
    }

    @Override
    public Long createSession(Long userId, String sessionName) {
        ChatSession session = new ChatSession();
        session.setUserId(userId);
        session.setSessionName(sessionName == null || sessionName.isEmpty() ? "新会话" : sessionName);
        session.setIsCollected(0);
        save(session);
        return session.getId();
    }

    @Override
    public boolean updateSessionName(Long sessionId, String newName) {
        ChatSession session = getById(sessionId);
        if (session == null) {
            return false;
        }
        session.setSessionName(newName);
        return updateById(session);
    }

    @Override
    public boolean toggleCollect(Long sessionId) {
        ChatSession session = getById(sessionId);
        if (session == null) {
            return false;
        }
        // 0→1，1→0 切换收藏状态
        session.setIsCollected(session.getIsCollected() == 0 ? 1 : 0);
        return updateById(session);
    }
}