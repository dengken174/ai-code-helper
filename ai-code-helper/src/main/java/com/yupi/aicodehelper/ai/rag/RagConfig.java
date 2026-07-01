package com.yupi.aicodehelper.ai.rag;

import com.yupi.aicodehelper.config.CustomEsEmbeddingStore;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.data.segment.TextSegment;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 每个 Agent 独立的 EmbeddingStore + ContentRetriever，
 * 对应各自的 ES 索引和专属知识库。
 */
@Configuration
@Slf4j
public class RagConfig {

    @Resource
    private EmbeddingModel qwenEmbeddingModel;

    @Resource
    private RestHighLevelClient esClient;

    private static final String INDEX_CODING = "ai_code_helper_emb";
    private static final String INDEX_INTERVIEW = "ai_code_helper_emb_interview";
    private static final String INDEX_RESEARCH = "ai_code_helper_emb_research";

    // ===================== EmbeddingStore Bean =====================

    @Bean
    public CustomEsEmbeddingStore codingEmbeddingStore() {
        var store = new CustomEsEmbeddingStore(esClient, INDEX_CODING);
        try {
            store.init();
        } catch (Exception e) {
            log.warn("ES 索引 {} 初始化失败（ES 不可用，RAG 功能暂不可用）: {}", INDEX_CODING, e.getMessage());
        }
        return store;
    }

    @Bean
    public CustomEsEmbeddingStore interviewEmbeddingStore() {
        var store = new CustomEsEmbeddingStore(esClient, INDEX_INTERVIEW);
        try {
            store.init();
        } catch (Exception e) {
            log.warn("ES 索引 {} 初始化失败（ES 不可用，RAG 功能暂不可用）: {}", INDEX_INTERVIEW, e.getMessage());
        }
        return store;
    }

    @Bean
    public CustomEsEmbeddingStore researchEmbeddingStore() {
        var store = new CustomEsEmbeddingStore(esClient, INDEX_RESEARCH);
        try {
            store.init();
        } catch (Exception e) {
            log.warn("ES 索引 {} 初始化失败（ES 不可用，RAG 功能暂不可用）: {}", INDEX_RESEARCH, e.getMessage());
        }
        return store;
    }

    // ===================== ContentRetriever Bean =====================

    @Bean
    public ContentRetriever codingContentRetriever(EmbeddingStore<TextSegment> codingEmbeddingStore) {
        return buildRetriever(codingEmbeddingStore);
    }

    @Bean
    public ContentRetriever interviewContentRetriever(EmbeddingStore<TextSegment> interviewEmbeddingStore) {
        return buildRetriever(interviewEmbeddingStore);
    }

    @Bean
    public ContentRetriever researchContentRetriever(EmbeddingStore<TextSegment> researchEmbeddingStore) {
        return buildRetriever(researchEmbeddingStore);
    }

    /** 为 Skill 动态创建 ES 索引 + ContentRetriever */
    public ContentRetriever getOrCreateSkillRetriever(String indexName, int maxResults, double minScore) {
        var store = new CustomEsEmbeddingStore(esClient, indexName);
        try {
            store.init();
        } catch (Exception e) {
            log.warn("ES 索引 {} 初始化失败: {}", indexName, e.getMessage());
        }
        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(store)
                .embeddingModel(qwenEmbeddingModel)
                .maxResults(maxResults)
                .minScore(minScore)
                .build();
    }

    private ContentRetriever buildRetriever(EmbeddingStore<TextSegment> store) {
        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(store)
                .embeddingModel(qwenEmbeddingModel)
                .maxResults(5)
                .minScore(0.5)
                .build();
    }
}