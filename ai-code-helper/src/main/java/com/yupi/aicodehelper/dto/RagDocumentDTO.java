package com.yupi.aicodehelper.dto;

import lombok.Data;

// RagDocumentDTO.java（前端提交参数）
@Data
public class RagDocumentDTO {
    private Long id;
    private String fileName;
    private String content;
    private Integer isEnabled;
}