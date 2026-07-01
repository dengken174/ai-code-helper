package com.yupi.aicodehelper.controller;

import com.yupi.aicodehelper.ai.model.Result;
import com.yupi.aicodehelper.common.PageResult;
import com.yupi.aicodehelper.dto.RagDocumentAddRequest;
import com.yupi.aicodehelper.entity.RagDocument;
import com.yupi.aicodehelper.service.RagDocumentService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/admin/rag")
public class RagAdminController {

    @Resource
    private RagDocumentService ragDocumentService;

    /**
     * 文档分页列表
     */
    @GetMapping("/page")
    public Result<PageResult<RagDocument>> page(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status
    ) {
        return Result.success(
                ragDocumentService.pageDocument(page, size, status)
        );
    }

    /**
     * 新增文档（手动录入）
     */
    @PostMapping("/add")
    public Result<Long> add(@RequestBody RagDocumentAddRequest request) {
        Long id = ragDocumentService.addDocument(request);
        return Result.success(id);
    }


    /**
     * 删除文档（同时删除向量）
     */
    @DeleteMapping("/delete")
    public Result<Boolean> delete(@RequestParam Long id) {
        ragDocumentService.deleteDocument(id);
        return Result.success(true);
    }

    /**
     * 启用 / 禁用文档
     */
    @PostMapping("/enable")
    public Result<Boolean> enable(
            @RequestParam Long id,
            @RequestParam Integer enable
    ) {
        ragDocumentService.enableDocument(id, enable);
        return Result.success(true);
    }

    /**
     * 触发向量化
     */
    @PostMapping("/embedding")
    public Result<Boolean> embedding(@RequestParam Long id) {
        ragDocumentService.embeddingDocument(id);
        return Result.success(true);
    }
}
