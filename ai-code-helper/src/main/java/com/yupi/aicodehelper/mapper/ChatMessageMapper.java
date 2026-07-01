package com.yupi.aicodehelper.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yupi.aicodehelper.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {

    /* ================= 基础统计 ================= */

    /**
     * 总会话数（distinct session_id）
     */
    @Select("SELECT COUNT(DISTINCT session_id) FROM t_chat_message")
    long countDistinctSessionId();

    /**
     * 活跃用户数（distinct user_id）
     */
    @Select("SELECT COUNT(DISTINCT user_id) FROM t_chat_message WHERE user_id IS NOT NULL")
    long countDistinctUserId();

    /* ================= 管理员面板核心接口 ================= */

    /**
     * 分页查询：每个会话的最后一条消息
     */
    @Select("""
        SELECT
            t1.session_id   AS sessionId,
            t1.create_time  AS createTime,
            t1.content      AS lastMessage
        FROM t_chat_message t1
        JOIN (
            SELECT session_id, MAX(create_time) AS max_time
            FROM t_chat_message
            GROUP BY session_id
        ) t2
        ON t1.session_id = t2.session_id
        AND t1.create_time = t2.max_time
        ORDER BY t1.create_time DESC
        LIMIT #{offset}, #{size}
    """)
    List<Map<String, Object>> selectSessionLastMessagePage(
            @Param("offset") int offset,
            @Param("size") int size
    );

//    dto
    /**
     * 根据 session_id 查询该会话的所有消息（按时间升序）
     */
    @Select("""
        SELECT *
        FROM t_chat_message
        WHERE session_id = #{sessionId}
        ORDER BY create_time ASC
    """)
    List<ChatMessage> selectListBySessionId(@Param("sessionId") Long sessionId);


    /**
     * 根据时间范围查询消息（用于日志 / 统计 / 定时任务）
     */
    @Select("""
        SELECT *
        FROM t_chat_message
        WHERE create_time BETWEEN #{startTime} AND #{endTime}
        ORDER BY create_time ASC
    """)
    List<ChatMessage> selectListByCreateTimeBetween(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );


    /**
     * 管理员面板：分页查询每个 session 的最后一条消息
     * （一条 SQL，避免 N+1 问题）
     */
    @Select("""
        SELECT
            t1.session_id  AS sessionId,
            t1.create_time AS createTime,
            t1.content     AS lastMessage
        FROM t_chat_message t1
        JOIN (
            SELECT session_id, MAX(create_time) AS max_time
            FROM t_chat_message
            GROUP BY session_id
        ) t2
        ON t1.session_id = t2.session_id
        AND t1.create_time = t2.max_time
        ORDER BY t1.create_time DESC
        LIMIT #{offset}, #{size}
    """)
    List<Map<String, Object>> selectSessionLastMessage(
            @Param("offset") int offset,
            @Param("size") Integer size
    );

    /* ================= 定时统计聚合 ================= */

    @Select("SELECT COUNT(*) FROM t_chat_message WHERE create_time BETWEEN #{startTime} AND #{endTime}")
    long countByCreateTimeBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    @Select("SELECT COUNT(*) FROM t_chat_message WHERE create_time BETWEEN #{startTime} AND #{endTime} AND message_type = #{messageType}")
    long countByCreateTimeBetweenAndType(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime, @Param("messageType") Integer messageType);

    @Select("SELECT COUNT(DISTINCT user_id) FROM t_chat_message WHERE create_time BETWEEN #{startTime} AND #{endTime} AND user_id IS NOT NULL")
    long countDistinctUserIdByCreateTimeBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    @Select("SELECT COUNT(DISTINCT session_id) FROM t_chat_message WHERE create_time BETWEEN #{startTime} AND #{endTime}")
    long countDistinctSessionIdByCreateTimeBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    @Select("SELECT COALESCE(AVG(response_time), 0) FROM t_chat_message WHERE create_time BETWEEN #{startTime} AND #{endTime} AND message_type = 1 AND response_time > 0")
    double avgResponseTimeByCreateTimeBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    @Select("SELECT COALESCE(MAX(response_time), 0) FROM t_chat_message WHERE create_time BETWEEN #{startTime} AND #{endTime} AND message_type = 1 AND response_time > 0")
    int maxResponseTimeByCreateTimeBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    @Select("SELECT response_time FROM t_chat_message WHERE create_time BETWEEN #{startTime} AND #{endTime} AND message_type = 1 AND response_time > 0 ORDER BY response_time ASC")
    List<Integer> selectResponseTimeListByCreateTimeBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
}
