package com.yupi.aicodehelper.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yupi.aicodehelper.entity.DailyStats;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DailyStatsMapper extends BaseMapper<DailyStats> {

    @Select("SELECT * FROM t_daily_stats WHERE stat_date = #{statDate}")
    DailyStats selectByStatDate(@Param("statDate") String statDate);

    @Insert("""
        INSERT INTO t_daily_stats (stat_date, total_sessions, total_messages, user_messages,
            ai_messages, api_calls, active_users, new_users, new_sessions,
            avg_response_ms, max_response_ms, p95_response_ms, error_count, error_rate)
        VALUES (#{statDate}, #{totalSessions}, #{totalMessages}, #{userMessages},
            #{aiMessages}, #{apiCalls}, #{activeUsers}, #{newUsers}, #{newSessions},
            #{avgResponseMs}, #{maxResponseMs}, #{p95ResponseMs}, #{errorCount}, #{errorRate})
        ON DUPLICATE KEY UPDATE
            total_sessions = VALUES(total_sessions),
            total_messages = VALUES(total_messages),
            user_messages  = VALUES(user_messages),
            ai_messages    = VALUES(ai_messages),
            api_calls      = VALUES(api_calls),
            active_users   = VALUES(active_users),
            new_users      = VALUES(new_users),
            new_sessions   = VALUES(new_sessions),
            avg_response_ms = VALUES(avg_response_ms),
            max_response_ms = VALUES(max_response_ms),
            p95_response_ms = VALUES(p95_response_ms),
            error_count    = VALUES(error_count),
            error_rate     = VALUES(error_rate)
    """)
    void upsertDailyStats(DailyStats stats);
}
