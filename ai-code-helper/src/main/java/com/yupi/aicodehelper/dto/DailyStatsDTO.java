package com.yupi.aicodehelper.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class DailyStatsDTO {
    private LocalDate statDate;
    private Long totalSessions;
    private Long totalMessages;
    private Long userMessages;
    private Long aiMessages;
    private Long apiCalls;
    private Integer activeUsers;
    private Integer newUsers;
    private Integer newSessions;
    private BigDecimal avgResponseMs;
    private Integer maxResponseMs;
    private Integer p95ResponseMs;
    private Integer errorCount;
    private BigDecimal errorRate;
}
