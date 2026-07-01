package com.yupi.aicodehelper.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("t_rag_document")
public class RagDocument implements Serializable {

    private Long id;

    /** 文档标题 */
    private String title;

    /** 文档内容 */
    private String content;

    /** 内容 hash（用于去重） */
    private String contentHash;

    /** Agent 类型：coding / interview / research */
    private String agentType;

    /** 来源类型：MANUAL / FILE */
    private String sourceType;

    /** 来源路径 */
    private String sourcePath;

    /** 分段数量 */
    private Integer segmentCount;

    /** 向量化状态：0-未处理 1-已完成 */
    private Integer embeddingStatus;

    /** 向量化时间 */
    private LocalDateTime embeddingTime;

    /** 使用的向量模型 */
    private String embeddingModel;

    /** 是否启用 */
    private Integer isEnabled;

    /** 备注 */
    private String remark;

    private Long createUser;
    private Long updateUser;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
