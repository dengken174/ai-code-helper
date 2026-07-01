package com.yupi.aicodehelper.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("t_chat_message")
public class ChatMessage {
    /**
     * 消息主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联会话ID
     */
    @TableField("session_id")
    private Long sessionId;

    /**
     * 关联用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 消息原始内容
     */
    @TableField("content")
    private String content;

    /**
     * 脱敏后内容
     */
    @TableField("clean_content")
    private String cleanContent;

    /**
     * 消息类型：0-用户发送，1-AI回复
     */
    @TableField("message_type")
    private Integer messageType;

    /**
     * AI响应耗时（ms）
     */
    @TableField("response_time")
    private Integer responseTime;

    /**
     * 创建时间（自动填充）
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}