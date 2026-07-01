package com.yupi.aicodehelper.service.impl;

import com.yupi.aicodehelper.dto.DailyStatsDTO;
import com.yupi.aicodehelper.dto.HourlyStatsDTO;
import com.yupi.aicodehelper.entity.ChatMessage;
import com.yupi.aicodehelper.mapper.ChatMessageMapper;
import com.yupi.aicodehelper.mapper.ChatSessionMapper;
import com.yupi.aicodehelper.mapper.UserMapper;
import com.yupi.aicodehelper.service.ConversationStatsService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class ConversationStatsServiceImpl implements ConversationStatsService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private ChatMessageMapper chatMessageMapper;

    @Resource
    private ChatSessionMapper chatSessionMapper;

    @Resource
    private UserMapper userMapper;

    private static final String DAILY_PREFIX = "stats:daily:";
    private static final String HOURLY_PREFIX = "stats:hourly:";
    private static final String ALERT_PREFIX = "stats:alert:";

    private static final long DAILY_TTL_HOURS = 72;
    private static final long HOURLY_TTL_HOURS = 3;

    // ======================== 实时计数器 ========================

    @Override
    public void incrementMessageStats(ChatMessage message) {
        try {
            String today = today();
            String hour = currentHour();

            // 总消息数
            incrAndExpire(DAILY_PREFIX + today + ":total_messages", DAILY_TTL_HOURS);

            Long userId = message.getUserId();
            Long sessionId = message.getSessionId();
            Integer messageType = message.getMessageType();

            if (messageType != null && messageType == 0) {
                // 用户消息
                incrAndExpire(DAILY_PREFIX + today + ":user_messages", DAILY_TTL_HOURS);
                if (userId != null) {
                    saddAndExpire(DAILY_PREFIX + today + ":active_users", String.valueOf(userId), DAILY_TTL_HOURS);
                }
                if (sessionId != null) {
                    saddAndExpire(DAILY_PREFIX + today + ":sessions", String.valueOf(sessionId), DAILY_TTL_HOURS);
                }
            } else if (messageType != null && messageType == 1) {
                // AI 回复
                incrAndExpire(DAILY_PREFIX + today + ":ai_messages", DAILY_TTL_HOURS);
                incrAndExpire(DAILY_PREFIX + today + ":api_calls", DAILY_TTL_HOURS);
                incrAndExpire(HOURLY_PREFIX + hour + ":api_calls", HOURLY_TTL_HOURS);

                Integer responseTime = message.getResponseTime();
                if (responseTime != null && responseTime > 0) {
                    stringRedisTemplate.opsForZSet().add(
                            DAILY_PREFIX + today + ":response_times",
                            System.nanoTime() + ":" + message.getId(),
                            responseTime);
                    stringRedisTemplate.expire(DAILY_PREFIX + today + ":response_times", DAILY_TTL_HOURS, TimeUnit.HOURS);
                }
            }
        } catch (Exception e) {
            log.warn("Redis stats increment failed, ignored", e);
        }
    }

    @Override
    public void incrementErrorCount() {
        try {
            String today = today();
            String hour = currentHour();
            incrAndExpire(DAILY_PREFIX + today + ":error_count", DAILY_TTL_HOURS);
            incrAndExpire(HOURLY_PREFIX + hour + ":error_count", HOURLY_TTL_HOURS);
        } catch (Exception e) {
            log.warn("Redis error count increment failed, ignored", e);
        }
    }

    // ======================== 每日聚合 ========================

    @Override
    public DailyStatsDTO aggregateDailyStats(String date) {
        LocalDate localDate = LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE);
        LocalDateTime startTime = localDate.atStartOfDay();
        LocalDateTime endTime = localDate.atTime(23, 59, 59, 999999999);

        DailyStatsDTO dto = new DailyStatsDTO();
        dto.setStatDate(localDate);

        // MySQL 聚合查询
        dto.setTotalMessages(chatMessageMapper.countByCreateTimeBetween(startTime, endTime));
        dto.setUserMessages(chatMessageMapper.countByCreateTimeBetweenAndType(startTime, endTime, 0));
        dto.setAiMessages(chatMessageMapper.countByCreateTimeBetweenAndType(startTime, endTime, 1));
        dto.setApiCalls(dto.getAiMessages());
        dto.setActiveUsers((int) chatMessageMapper.countDistinctUserIdByCreateTimeBetween(startTime, endTime));
        dto.setTotalSessions(chatMessageMapper.countDistinctSessionIdByCreateTimeBetween(startTime, endTime));
        dto.setNewUsers((int) userMapper.countByCreateTimeBetween(startTime, endTime));
        dto.setNewSessions((int) chatSessionMapper.countByCreateTimeBetween(startTime, endTime));

        // 响应时间
        double avgMs = chatMessageMapper.avgResponseTimeByCreateTimeBetween(startTime, endTime);
        dto.setAvgResponseMs(BigDecimal.valueOf(avgMs).setScale(2, RoundingMode.HALF_UP));

        int maxMs = chatMessageMapper.maxResponseTimeByCreateTimeBetween(startTime, endTime);
        dto.setMaxResponseMs(maxMs);

        // P95
        List<Integer> responseTimes = chatMessageMapper.selectResponseTimeListByCreateTimeBetween(startTime, endTime);
        int p95 = computeP95(responseTimes);
        dto.setP95ResponseMs(p95);

        // 错误数：从 Redis 读取（每日任务只在凌晨跑，此时 Redis 热度低）
        String errorKey = DAILY_PREFIX + date + ":error_count";
        String errorVal = stringRedisTemplate.opsForValue().get(errorKey);
        int errorCount = 0;
        if (errorVal != null) {
            try {
                errorCount = Integer.parseInt(errorVal);
            } catch (NumberFormatException ignored) {
            }
        }
        dto.setErrorCount(errorCount);

        // 错误率
        long denominator = Math.max(dto.getApiCalls(), 1);
        double errorRate = errorCount * 100.0 / denominator;
        dto.setErrorRate(BigDecimal.valueOf(errorRate).setScale(2, RoundingMode.HALF_UP));

        return dto;
    }

    // ======================== 每小时监控 ========================

    @Override
    public HourlyStatsDTO getCurrentHourStats() {
        String hour = currentHour();
        HourlyStatsDTO dto = new HourlyStatsDTO();
        dto.setHour(hour);

        String errorVal = stringRedisTemplate.opsForValue().get(HOURLY_PREFIX + hour + ":error_count");
        dto.setErrorCount(errorVal != null ? Long.parseLong(errorVal) : 0);

        String apiVal = stringRedisTemplate.opsForValue().get(HOURLY_PREFIX + hour + ":api_calls");
        dto.setTotalApiCalls(apiVal != null ? Long.parseLong(apiVal) : 0);

        dto.setErrorRate(dto.getTotalApiCalls() > 0
                ? dto.getErrorCount() * 100.0 / dto.getTotalApiCalls()
                : 0.0);

        // 活跃用户数（从当日的 active_users set 获取）
        String today = today();
        Long activeUserCount = stringRedisTemplate.opsForSet().size(DAILY_PREFIX + today + ":active_users");
        dto.setActiveUsers(activeUserCount != null ? activeUserCount : 0);

        return dto;
    }

    // ======================== 告警去重 ========================

    @Override
    public boolean shouldSendAlert(String alertType, long cooldownMinutes) {
        String key = ALERT_PREFIX + alertType;
        Duration ttl = Duration.ofMinutes(cooldownMinutes);
        Boolean absent = stringRedisTemplate.opsForValue().setIfAbsent(key, String.valueOf(System.currentTimeMillis()), ttl);
        return Boolean.TRUE.equals(absent);
    }

    @Override
    public void markAlertSent(String alertType) {
        // shouldSendAlert already sets the key; no-op for explicit calls
    }

    // ======================== 内部工具 ========================

    private void incrAndExpire(String key, long ttlHours) {
        stringRedisTemplate.opsForValue().increment(key, 1);
        stringRedisTemplate.expire(key, ttlHours, TimeUnit.HOURS);
    }

    private void saddAndExpire(String key, String member, long ttlHours) {
        stringRedisTemplate.opsForSet().add(key, member);
        stringRedisTemplate.expire(key, ttlHours, TimeUnit.HOURS);
    }

    private static String today() {
        return LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    private static String currentHour() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd:HH"));
    }

    private static int computeP95(List<Integer> sortedResponseTimes) {
        if (sortedResponseTimes == null || sortedResponseTimes.isEmpty()) {
            return 0;
        }
        // 列表已从 SQL ORDER BY ASC 排序
        int index = (int) Math.ceil(0.95 * sortedResponseTimes.size()) - 1;
        return sortedResponseTimes.get(Math.max(index, 0));
    }
}
