package com.yupi.aicodehelper.dto;

import lombok.Data;

@Data
public class HourlyStatsDTO {
    private String hour;
    private long errorCount;
    private long totalApiCalls;
    private double errorRate;
    private long activeUsers;
}
