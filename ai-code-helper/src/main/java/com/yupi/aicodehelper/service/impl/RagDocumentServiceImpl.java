package com.yupi.aicodehelper.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.aicodehelper.common.PageResult;
import com.yupi.aicodehelper.dto.RagDocumentAddRequest;
import com.yupi.aicodehelper.entity.RagDocument;
import com.yupi.aicodehelper.mapper.RagDocumentMapper;
import com.yupi.aicodehelper.service.RagDocumentService;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class RagDocumentServiceImpl
        extends ServiceImpl<RagDocumentMapper, RagDocument>
        implements RagDocumentService {

    @Resource
    private EmbeddingModel qwenEmbeddingModel;

    @Autowired
    private RagDocumentMapper ragDocumentMapper;

    @Autowired
    @Qualifier("codingEmbeddingStore")
    private EmbeddingStore<TextSegment> codingStore;

    @Autowired
    @Qualifier("interviewEmbeddingStore")
    private EmbeddingStore<TextSegment> interviewStore;

    @Autowired
    @Qualifier("researchEmbeddingStore")
    private EmbeddingStore<TextSegment> researchStore;
    /**
     * 文档分页
     */
    @Override
    public PageResult<RagDocument> pageDocument(int page, int size, Integer status) {

        Page<RagDocument> mpPage = new Page<>(page, size);

        LambdaQueryWrapper<RagDocument> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(RagDocument::getIsEnabled, status);
        }
        wrapper.orderByDesc(RagDocument::getCreateTime);

        this.page(mpPage, wrapper);

        PageResult<RagDocument> result = new PageResult<>();
        result.setRecords(mpPage.getRecords());
        result.setTotal(mpPage.getTotal());
        result.setSize(size);
        result.setCurrent((long) page);
        result.setPages(mpPage.getPages());

        return result;
    }

    /**
     * 新增文档
     */
    @Override
    public Long addDocument(RagDocumentAddRequest request) {
        RagDocument doc = new RagDocument();
        doc.setTitle(request.getTitle());
        doc.setContent(request.getContent());
        doc.setAgentType(request.getAgentType() != null ? request.getAgentType() : "coding");
        doc.setSegmentCount(0);
        doc.setIsEnabled(1);
        doc.setCreateTime(LocalDateTime.now());
        doc.setUpdateTime(LocalDateTime.now());

        ragDocumentMapper.insert(doc);
        return doc.getId();
    }


    /**
     * 删除文档（数据库 + 向量）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDocument(Long id) {

        RagDocument doc = getById(id);
        if (doc == null) {
            return;
        }

        // bug:dnegken    todo⚠️ ES EmbeddingStore 不支持 Predicate 精确删除
        // 直接删 DB，向量通过 docId 逻辑隔离
        removeById(id);

        log.info("删除RAG文档完成，docId={}", id);
    }

    /**
     * 启用 / 禁用
     */
    @Override
    public void enableDocument(Long id, Integer enable) {
        RagDocument doc = getById(id);
        if (doc == null) {
            return;
        }
        doc.setIsEnabled(enable);
        doc.setUpdateTime(LocalDateTime.now());
        updateById(doc);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void embeddingDocument(Long id) {

        RagDocument doc = getById(id);
        if (doc == null || doc.getIsEnabled() == 0) {
            throw new RuntimeException("文档不存在或未启用");
        }

        // 1. 构造 Metadata（LangChain4j 专用）
        Metadata metadata = new Metadata();
        metadata.put("docId", String.valueOf(id));
        metadata.put("title", doc.getTitle());
        metadata.put("sourceType", doc.getSourceType());

        if (doc.getSourcePath() != null) {
            metadata.put("sourcePath", doc.getSourcePath());
        }

        // 2. 构造 TextSegment
        TextSegment segment = TextSegment.from(
                doc.getContent(),
                metadata
        );

        // 3. 根据 agentType 选择对应的向量库写入
        EmbeddingStore<TextSegment> targetStore = switch (doc.getAgentType()) {
            case "interview" -> interviewStore;
            case "research" -> researchStore;
            default -> codingStore;
        };
        targetStore.add(
                qwenEmbeddingModel.embed(segment).content(),
                segment
        );

        // 4. 更新数据库状态
        doc.setSegmentCount(1);
        doc.setEmbeddingStatus(1);
        doc.setEmbeddingTime(LocalDateTime.now());
        doc.setEmbeddingModel(qwenEmbeddingModel.getClass().getSimpleName());
        doc.setUpdateTime(LocalDateTime.now());

        updateById(doc);

        log.info("RAG文档向量化完成，docId={}, title={}", id, doc.getTitle());
    }

}

