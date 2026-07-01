package com.yupi.aicodehelper.service;

import com.yupi.aicodehelper.dto.DailyStatsDTO;
import com.yupi.aicodehelper.dto.HourlyStatsDTO;
import com.yupi.aicodehelper.entity.ChatMessage;

public interface ConversationStatsService {

    void incrementMessageStats(ChatMessage message);

    void incrementErrorCount();

    DailyStatsDTO aggregateDailyStats(String date);

    HourlyStatsDTO getCurrentHourStats();

    boolean shouldSendAlert(String alertType, long cooldownMinutes);

    void markAlertSent(String alertType);
}
