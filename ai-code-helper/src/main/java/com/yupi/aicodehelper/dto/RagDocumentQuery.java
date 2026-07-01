package com.yupi.aicodehelper.dto;

import lombok.Data;

// RagDocumentQuery.java（查询参数）
@Data
public class RagDocumentQuery {
    private String fileName; // 文件名模糊查询
    private Integer isEnabled; // 是否启用
    private Integer pageNum = 1; // 页码
    private Integer pageSize = 10; // 页大小
}

