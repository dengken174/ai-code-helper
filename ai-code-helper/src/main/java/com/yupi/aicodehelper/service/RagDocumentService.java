package com.yupi.aicodehelper.service;

import com.yupi.aicodehelper.common.PageResult;
import com.yupi.aicodehelper.dto.RagDocumentAddRequest;
import com.yupi.aicodehelper.entity.RagDocument;

public interface RagDocumentService {

    PageResult<RagDocument> pageDocument(int page, int size, Integer status);
//使用dto接收前端传参
    Long addDocument(RagDocumentAddRequest request);

    void deleteDocument(Long id);

    void enableDocument(Long id, Integer enable);

    void embeddingDocument(Long id);
}
