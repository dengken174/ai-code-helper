package com.yupi.aicodehelper.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 新增 RAG 文档请求 DTO
 */
@Data
public class RagDocumentAddRequest implements Serializable {

    /**
     * Agent 类型：coding / interview / research
     */
    private String agentType;

    /**
     * 文档标题
     */
    private String title;

    /**
     * 文档内容（原始文本）
     */
    private String content;
}
