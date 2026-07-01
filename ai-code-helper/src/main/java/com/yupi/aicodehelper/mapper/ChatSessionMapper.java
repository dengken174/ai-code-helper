package com.yupi.aicodehelper.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yupi.aicodehelper.entity.ChatSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 会话Mapper接口
 */
@Mapper
public interface ChatSessionMapper extends BaseMapper<ChatSession> {
    /**
     * 根据用户ID查询会话列表
     */
    List<ChatSession> selectListByUserId(Long userId);

    @Select("SELECT COUNT(*) FROM t_chat_session WHERE create_time BETWEEN #{startTime} AND #{endTime}")
    long countByCreateTimeBetween(@Param("startTime") java.time.LocalDateTime startTime, @Param("endTime") java.time.LocalDateTime endTime);

    @Select("SELECT COUNT(*) FROM t_chat_session WHERE create_time BETWEEN #{startTime} AND #{endTime} AND is_collected = 1")
    long countCollectedByCreateTimeBetween(@Param("startTime") java.time.LocalDateTime startTime, @Param("endTime") java.time.LocalDateTime endTime);
}