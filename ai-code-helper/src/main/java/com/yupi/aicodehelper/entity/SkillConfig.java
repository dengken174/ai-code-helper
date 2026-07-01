package com.yupi.aicodehelper.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("t_skill_config")
public class SkillConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("name")
    private String name;

    @TableField("description")
    private String description;

    @TableField("icon")
    private String icon;

    @TableField("system_prompt")
    private String systemPrompt;

    @TableField("enabled_tools")
    private String enabledTools;

    @TableField("temperature")
    private Double temperature;

    @TableField("max_tokens")
    private Integer maxTokens;

    @TableField("max_react_loops")
    private Integer maxReactLoops;

    @TableField("rag_max_results")
    private Integer ragMaxResults;

    @TableField("rag_min_score")
    private Double ragMinScore;

    @TableField("is_enabled")
    private Integer isEnabled;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
