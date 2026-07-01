package com.yupi.aicodehelper.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("t_daily_stats")
public class DailyStats {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("stat_date")
    private LocalDate statDate;

    @TableField("total_sessions")
    private Long totalSessions;

    @TableField("total_messages")
    private Long totalMessages;

    @TableField("user_messages")
    private Long userMessages;

    @TableField("ai_messages")
    private Long aiMessages;

    @TableField("api_calls")
    private Long apiCalls;

    @TableField("active_users")
    private Integer activeUsers;

    @TableField("new_users")
    private Integer newUsers;

    @TableField("new_sessions")
    private Integer newSessions;

    @TableField("avg_response_ms")
    private BigDecimal avgResponseMs;

    @TableField("max_response_ms")
    private Integer maxResponseMs;

    @TableField("p95_response_ms")
    private Integer p95ResponseMs;

    @TableField("error_count")
    private Integer errorCount;

    @TableField("error_rate")
    private BigDecimal errorRate;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
