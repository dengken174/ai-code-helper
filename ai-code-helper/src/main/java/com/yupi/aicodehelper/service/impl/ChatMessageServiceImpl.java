package com.yupi.aicodehelper.service.impl;

import cn.hutool.json.JSON;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import com.yupi.aicodehelper.entity.ChatMessage;
import com.yupi.aicodehelper.mapper.ChatMessageMapper;
import com.yupi.aicodehelper.service.ChatMessageService;
import com.yupi.aicodehelper.service.ConversationStatsService;
import com.yupi.aicodehelper.utils.SensitiveDataUtils;
import jakarta.annotation.Resource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;



/**
 * 消息服务实现类
 */
@Service
public class ChatMessageServiceImpl extends ServiceImpl<ChatMessageMapper, ChatMessage> implements ChatMessageService {

    @Resource
    private ChatMessageMapper chatMessageMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private ConversationStatsService conversationStatsService;

    // Redis缓存key前缀
    private static final String REDIS_KEY_PREFIX = "chat:session:";
    // Redis缓存过期时间（2小时）
    private static final long REDIS_EXPIRE_HOURS = 2;

    @Override
    public List<ChatMessage> listBySessionId(Long sessionId) {
        return chatMessageMapper.selectListBySessionId(sessionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveMessage(ChatMessage message) {
        // 1. 保存到MySQL
        boolean saveFlag = save(message);
        if (!saveFlag) {
            return false;
        }
        // 2. 同步到Redis缓存（用户ID:会话ID 作为key）
        String redisKey = REDIS_KEY_PREFIX + message.getUserId() + ":" + message.getSessionId();
        stringRedisTemplate.opsForList().rightPush(redisKey, String.valueOf(message));
        stringRedisTemplate.expire(redisKey, REDIS_EXPIRE_HOURS, TimeUnit.HOURS);

        // 3. 更新实时统计计数器
        conversationStatsService.incrementMessageStats(message);

        return true;
    }

    @Override
    public List<ChatMessage> listByCreateTimeBetween(LocalDateTime startTime, LocalDateTime endTime) {
        return chatMessageMapper.selectListByCreateTimeBetween(startTime, endTime);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchUpdateCleanContent(List<ChatMessage> messageList) {
        if (messageList.isEmpty()) {
            return true;
        }
        // 批量脱敏并更新
        messageList.forEach(message -> {
            String cleanContent = SensitiveDataUtils.desensitize(message.getContent());
            message.setCleanContent(cleanContent);
        });
        return updateBatchById(messageList);
    }
}