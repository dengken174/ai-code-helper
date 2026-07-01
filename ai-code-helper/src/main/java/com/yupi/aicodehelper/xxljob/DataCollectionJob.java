package com.yupi.aicodehelper.xxljob;

import com.xxl.job.core.handler.annotation.XxlJob;
import com.yupi.aicodehelper.dto.DailyStatsDTO;
import com.yupi.aicodehelper.dto.HourlyStatsDTO;
import com.yupi.aicodehelper.entity.DailyStats;
import com.yupi.aicodehelper.mapper.DailyStatsMapper;
import com.yupi.aicodehelper.service.ConversationStatsService;
import com.yupi.aicodehelper.utils.DateUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
public class DataCollectionJob {

    @Resource
    private ConversationStatsService conversationStatsService;

    @Resource
    private DailyStatsMapper dailyStatsMapper;

    /**
     * 每日数据聚合任务（XXL-Job 控制台配置 cron，建议 00:05 执行）
     */
    @XxlJob("dailyDataCollectionJob")
    public void dailyDataCollection() {
        log.info("每日数据聚合任务开始，时间：{}", LocalDateTime.now());

        try {
            String yesterday = DateUtils.getYesterDay();

            // 幂等检查：已统计过则跳过
            DailyStats existing = dailyStatsMapper.selectByStatDate(yesterday);
            if (existing != null) {
                log.info("昨日的统计数据已存在，跳过重复聚合，date={}", yesterday);
                return;
            }

            // 从 MySQL 聚合昨日数据
            DailyStatsDTO dto = conversationStatsService.aggregateDailyStats(yesterday);

            // 转为实体并写入数据库
            DailyStats stats = toEntity(dto);
            dailyStatsMapper.upsertDailyStats(stats);

            Map<String, Object> summary = buildSummary(dto);
            log.info("每日数据聚合成功，date={}, stats={}", yesterday, summary);

        } catch (Exception e) {
            log.error("每日数据聚合任务失败", e);
            conversationStatsService.incrementErrorCount();
            throw new RuntimeException("每日数据聚合失败", e);
        }
    }

    /**
     * 每小时监控告警任务（XXL-Job 控制台配置 cron，建议每 10 分钟执行一次）
     */
    @XxlJob("hourlyMonitorJob")
    public void hourlyMonitor() {
        log.info("每小时监控任务开始，时间：{}", LocalDateTime.now());

        try {
            HourlyStatsDTO stats = conversationStatsService.getCurrentHourStats();

            long errorCount = stats.getErrorCount();
            long apiCalls = stats.getTotalApiCalls();
            double errorRate = stats.getErrorRate();

            log.info("当前小时监控摘要 — hour={}, apiCalls={}, errorCount={}, errorRate={:.2f}%, activeUsers={}",
                    stats.getHour(), apiCalls, errorCount, errorRate, stats.getActiveUsers());

            // 错误率告警（阈值 5%）
            if (apiCalls > 10 && errorRate > 5.0) {
                if (conversationStatsService.shouldSendAlert("error_rate", 30)) {
                    sendErrorAlert(errorRate, errorCount, apiCalls, stats.getHour());
                }
            }

            // 零流量告警（连续两小时）
            if (apiCalls == 0) {
                checkLowTraffic(stats.getHour());
            }

        } catch (Exception e) {
            log.error("每小时监控任务执行失败", e);
        }
    }

    // ======================== 辅助方法 ========================

    private void sendErrorAlert(double errorRate, long errorCount, long apiCalls, String hour) {
        log.warn("告警：小时错误率过高 — hour={}, errorRate={:.2f}%, errorCount={}, apiCalls={}",
                hour, errorRate, errorCount, apiCalls);
        // TODO: 接入 webhook / 邮件 / 钉钉 / 飞书 告警通道
    }

    private void checkLowTraffic(String currentHour) {
        // 使用告警去重 key 避免反复告警
        if (conversationStatsService.shouldSendAlert("no_traffic", 120)) {
            log.warn("告警：当前小时零流量 — hour={}", currentHour);
        }
    }

    private DailyStats toEntity(DailyStatsDTO dto) {
        DailyStats e = new DailyStats();
        e.setStatDate(dto.getStatDate());
        e.setTotalSessions(dto.getTotalSessions());
        e.setTotalMessages(dto.getTotalMessages());
        e.setUserMessages(dto.getUserMessages());
        e.setAiMessages(dto.getAiMessages());
        e.setApiCalls(dto.getApiCalls());
        e.setActiveUsers(dto.getActiveUsers());
        e.setNewUsers(dto.getNewUsers());
        e.setNewSessions(dto.getNewSessions());
        e.setAvgResponseMs(dto.getAvgResponseMs());
        e.setMaxResponseMs(dto.getMaxResponseMs());
        e.setP95ResponseMs(dto.getP95ResponseMs());
        e.setErrorCount(dto.getErrorCount());
        e.setErrorRate(dto.getErrorRate());
        return e;
    }

    private Map<String, Object> buildSummary(DailyStatsDTO dto) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("date", dto.getStatDate());
        m.put("totalSessions", dto.getTotalSessions());
        m.put("totalMessages", dto.getTotalMessages());
        m.put("userMessages", dto.getUserMessages());
        m.put("aiMessages", dto.getAiMessages());
        m.put("activeUsers", dto.getActiveUsers());
        m.put("newUsers", dto.getNewUsers());
        m.put("avgResponseMs", dto.getAvgResponseMs());
        m.put("p95ResponseMs", dto.getP95ResponseMs());
        m.put("errorCount", dto.getErrorCount());
        m.put("errorRate", dto.getErrorRate());
        return m;
    }
}
