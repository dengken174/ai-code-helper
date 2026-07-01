package com.yupi.aicodehelper.config;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.filter.Filter;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.admin.indices.delete.DeleteIndexRequest;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.index.IndexResponse;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.support.master.AcknowledgedResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.CreateIndexRequest;
import org.elasticsearch.client.indices.GetIndexRequest;
import org.elasticsearch.common.xcontent.XContentBuilder;
import org.elasticsearch.common.xcontent.XContentFactory;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.index.query.functionscore.ScriptScoreQueryBuilder;
import org.elasticsearch.index.reindex.DeleteByQueryRequest;
import org.elasticsearch.script.Script;
import org.elasticsearch.script.ScriptType;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
// 补充缺失的导入：BulkResponse.Item
import org.elasticsearch.action.bulk.BulkItemResponse;


import java.util.*;

/**
 * 适配低版本 LangChain4j 的 ES 向量存储（修复 TextSegment 序列化 + 向量维度异常问题）
 * 完全对齐 EmbeddingStore<TextSegment> 接口，RAG 上层逻辑无需改动。
 * indexName 由构造函数注入，支持多 Agent 独立索引。
 */
@Slf4j
public class CustomEsEmbeddingStore implements EmbeddingStore<TextSegment> {

    private final RestHighLevelClient esClient;
    private final String indexName;
    // 目标向量维度（text-embedding-v4 固定为 768）
    private static final int TARGET_VECTOR_DIMS = 768;
    // ES 字段映射
    private static final String FIELD_VECTOR = "vector";
    private static final String FIELD_CONTENT = "content";

    public CustomEsEmbeddingStore(RestHighLevelClient esClient, String indexName) {
        this.esClient = esClient;
        this.indexName = indexName;
    }

    public void init() throws Exception {
        GetIndexRequest getRequest = new GetIndexRequest(indexName);
        boolean exists = esClient.indices().exists(getRequest, RequestOptions.DEFAULT);
        if (!exists) {
            createVectorIndex();
            log.info("ES 向量索引 {} 已创建", indexName);
        } else {
            log.info("ES 向量索引 {} 已存在，跳过创建", indexName);
        }
    }

    /**
     * 校验并修正向量维度（强制对齐 768 维）
     * @param originalVector 原始向量
     * @return 768 维向量
     */
    private float[] fixVectorDimension(float[] originalVector) {
        float[] fixedVector = new float[TARGET_VECTOR_DIMS];

        // 1. 如果原始向量维度 > 768：截断前 768 维
        if (originalVector.length > TARGET_VECTOR_DIMS) {
            log.debug("向量维度超出 768 维（实际：{}），已截断", originalVector.length);
            System.arraycopy(originalVector, 0, fixedVector, 0, TARGET_VECTOR_DIMS);
        }
        // 2. 如果原始向量维度 < 768：补 0
        else if (originalVector.length < TARGET_VECTOR_DIMS) {
            log.debug("向量维度不足 768 维（实际：{}），已补 0", originalVector.length);
            System.arraycopy(originalVector, 0, fixedVector, 0, originalVector.length);
            Arrays.fill(fixedVector, originalVector.length, TARGET_VECTOR_DIMS, 0.0f);
        }
        // 3. 维度一致：直接返回
        else {
            fixedVector = originalVector;
        }
        return fixedVector;
    }

    /**
     * 重建 ES 向量索引（解决历史映射维度错误问题）
     */
    public void rebuildVectorIndex() throws Exception {
        // 1. 删除旧索引
        if (esClient.indices().exists(new GetIndexRequest(indexName), RequestOptions.DEFAULT)) {
            DeleteIndexRequest deleteRequest = new DeleteIndexRequest(indexName);
            AcknowledgedResponse deleteResp = esClient.indices().delete(deleteRequest, RequestOptions.DEFAULT);
            if (!deleteResp.isAcknowledged()) {
                throw new RuntimeException("删除旧索引失败：" + indexName);
            }
            log.info("旧索引 {} 已删除", indexName);
        }
        // 2. 重建新索引（确保 dims=768）
        createVectorIndex();
    }

    // ------------------------------ 核心存储方法（修复 TextSegment 序列化 + 向量维度问题） ------------------------------
    @Override
    public String add(Embedding embedding, TextSegment textSegment) {
        String vectorId = UUID.randomUUID().toString().replace("-", "");
        try {
            // 修正向量维度
            float[] fixedVector = fixVectorDimension(embedding.vector());
            // 打印向量维度（排查问题用）
            log.debug("写入向量维度：{}，目标维度：{}", fixedVector.length, TARGET_VECTOR_DIMS);

            // 构建 ES 文档（仅存储基础类型：向量 + 文本）
            XContentBuilder doc = XContentFactory.jsonBuilder()
                    .startObject()
                    .field(FIELD_VECTOR, fixedVector) // 使用修正后的向量
                    .field(FIELD_CONTENT, textSegment.text()) // 仅存储文本内容（String 类型）
                    .endObject();

            // 写入 ES（指定 ID = 向量ID）
            IndexRequest request = new IndexRequest(indexName);
            request.id(vectorId);
            request.source(doc);

            IndexResponse response = esClient.index(request, RequestOptions.DEFAULT);
            log.debug("ES 写入向量成功，ID：{}", response.getId());
            return response.getId();
        } catch (Exception e) {
            log.error("ES 写入向量失败，ID：{}", vectorId, e);
            throw new RuntimeException("ES 写入向量失败", e);
        }
    }

    @Override
    public void add(String id, Embedding embedding) {
        add(id, embedding, TextSegment.from(""));
    }


    public void add(String vectorId, Embedding embedding, TextSegment textSegment) {
        try {
            // 修正向量维度
            float[] fixedVector = fixVectorDimension(embedding.vector());

            XContentBuilder doc = XContentFactory.jsonBuilder()
                    .startObject()
                    .field(FIELD_VECTOR, fixedVector)
                    .field(FIELD_CONTENT, textSegment.text())
                    .endObject();

            IndexRequest request = new IndexRequest(indexName);
            request.id(vectorId);
            request.source(doc);

            esClient.index(request, RequestOptions.DEFAULT);
            log.debug("ES 写入指定ID向量成功，ID：{}", vectorId);
        } catch (Exception e) {
            log.error("ES 写入指定ID向量失败，ID：{}", vectorId, e);
            throw new RuntimeException("ES 写入指定ID向量失败", e);
        }
    }

    @Override
    public List<String> addAll(List<Embedding> embeddings, List<TextSegment> textSegments) {
        if (embeddings.size() != textSegments.size()) {
            throw new IllegalArgumentException("向量数量与文本片段数量不一致：向量数=" + embeddings.size() + "，文本数=" + textSegments.size());
        }

        BulkRequest bulkRequest = new BulkRequest();
        List<String> ids = new ArrayList<>();

        for (int i = 0; i < embeddings.size(); i++) {
            String vectorId = UUID.randomUUID().toString().replace("-", "");
            ids.add(vectorId);

            try {
                // 修正向量维度
                float[] fixedVector = fixVectorDimension(embeddings.get(i).vector());

                XContentBuilder doc = XContentFactory.jsonBuilder()
                        .startObject()
                        .field(FIELD_VECTOR, fixedVector)
                        .field(FIELD_CONTENT, textSegments.get(i).text())
                        .endObject();

                IndexRequest request = new IndexRequest(indexName);
                request.id(vectorId);
                request.source(doc);

                bulkRequest.add(request);
            } catch (Exception e) {
                log.error("ES 批量构建文档失败，索引：{}，ID：{}，已跳过", i, vectorId, e);
            }
        }

        try {
            if (bulkRequest.numberOfActions() == 0) {
                log.warn("无有效批量写入请求，跳过");
                return ids;
            }

            BulkResponse bulkResponse = esClient.bulk(bulkRequest, RequestOptions.DEFAULT);
            // 逐个检查失败项，增加容错（修复：使用 BulkItemResponse 替代 Item）
            if (bulkResponse.hasFailures()) {
                int failedCount = 0;
                for (BulkItemResponse item : bulkResponse.getItems()) {
                    if (item.isFailed()) {
                        failedCount++;
                        log.error("单条向量写入失败，ID：{}，原因：{}",
                                item.getId(), item.getFailureMessage());
                    }
                }
                log.warn("ES 批量写入完成，总请求：{}，成功：{}，失败：{}",
                        bulkRequest.numberOfActions(),
                        bulkRequest.numberOfActions() - failedCount,
                        failedCount);
            } else {
                log.info("ES 批量写入向量成功，共写入 {} 条", ids.size());
            }
        } catch (Exception e) {
            log.error("ES 批量请求执行失败", e);
            throw new RuntimeException("ES 批量请求执行失败", e);
        }

        return ids;
    }

    @Override
    public String add(Embedding embedding) {
        return add(embedding, TextSegment.from(""));
    }

    @Override
    public List<String> addAll(List<Embedding> embeddings) {
        List<String> ids = new ArrayList<>();
        for (Embedding embedding : embeddings) {
            // 打印原始向量维度（排查问题用）
            log.debug("原始向量维度：{}", embedding.vector().length);
            ids.add(add(embedding));
        }
        return ids;
    }

    // ------------------------------ 核心检索方法（与 Redis 版本逻辑对齐） ------------------------------
    @Override
    public EmbeddingSearchResult<TextSegment> search(EmbeddingSearchRequest request) {
        // 完全复用 Redis 版本的入参逻辑，仅替换底层检索方式
        Embedding queryEmbedding = request.queryEmbedding();
        int maxResults = request.maxResults();
        double minScore = request.minScore();

        try {
            // 修正查询向量维度
            float[] fixedQueryVector = fixVectorDimension(queryEmbedding.vector());

            // 1. ES 内置余弦相似度脚本（替代 Redis 手动计算）
            Script scoreScript = new Script(
                    ScriptType.INLINE,
                    "painless",
                    "cosineSimilarity(params.queryVector, doc['" + FIELD_VECTOR + "']) + 1.0", // +1 避免负分
                    Collections.singletonMap("queryVector", fixedQueryVector)
            );

            // 2. 构建 script_score 查询（替代 Redis 遍历所有向量）
            ScriptScoreQueryBuilder scoreQuery = QueryBuilders.scriptScoreQuery(
                    QueryBuilders.matchAllQuery(), // 全量检索（可扩展为关键词过滤）
                    scoreScript
            );

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
            sourceBuilder.query(scoreQuery);
            sourceBuilder.size(maxResults); // 限制返回数量

            // 3. 执行 ES 检索
            SearchRequest searchRequest = new SearchRequest(indexName);
            searchRequest.source(sourceBuilder);
            SearchResponse response = esClient.search(searchRequest, RequestOptions.DEFAULT);

            // 4. 解析结果（对齐 Redis 版本的 EmbeddingMatch 结构）
            List<EmbeddingMatch<TextSegment>> matches = new ArrayList<>();
            for (SearchHit hit : response.getHits().getHits()) {
                // 还原相似度分数（ES 返回的是 余弦值+1，需减 1）
                double score = hit.getScore() - 1.0;
                if (score < minScore) {
                    continue;
                }

                // 解析文本内容（仅存储 String 类型，避免序列化问题）
                Map<String, Object> sourceMap = hit.getSourceAsMap();
                String text = (String) sourceMap.get(FIELD_CONTENT);
                TextSegment textSegment = TextSegment.from(text); // 重构 TextSegment

                // 解析向量，构建 Embedding 对象
                List<Number> vectorList = (List<Number>) sourceMap.get(FIELD_VECTOR);
                float[] vectorArray = new float[vectorList.size()];
                for (int i = 0; i < vectorList.size(); i++) {
                    vectorArray[i] = vectorList.get(i).floatValue();
                }
                Embedding matchEmbedding = new Embedding(vectorArray);

                // 构建 EmbeddingMatch（与 Redis 版本结构完全一致）
                EmbeddingMatch<TextSegment> match = new EmbeddingMatch<>(
                        score,          // 相似度分数
                        hit.getId(),    // 向量ID（ES 文档ID）
                        matchEmbedding, // 匹配的向量
                        textSegment     // 匹配的文本片段
                );
                matches.add(match);
            }

            // 5. 按相似度排序
            matches.sort((m1, m2) -> Double.compare(m2.score(), m1.score()));
            log.info("ES 向量检索完成，匹配到 {} 条结果", matches.size());
            return new EmbeddingSearchResult<>(matches);
        } catch (Exception e) {
            log.error("ES 向量检索失败", e);
            throw new RuntimeException("ES 向量检索失败", e);
        }
    }

    // ------------------------------ 其他接口实现 ------------------------------
    @Override
    public void remove(String id) {
        try {
            esClient.delete(new DeleteRequest(indexName, id), RequestOptions.DEFAULT);
            log.debug("ES 删除向量成功，ID：{}", id);
        } catch (Exception e) {
            log.error("ES 删除向量失败，ID：{}", id, e);
            throw new RuntimeException("ES 删除向量失败", e);
        }
    }

    @Override
    public void removeAll(Collection<String> ids) {
        BulkRequest bulkRequest = new BulkRequest();
        for (String id : ids) {
            bulkRequest.add(new DeleteRequest(indexName, id));
        }
        try {
            esClient.bulk(bulkRequest, RequestOptions.DEFAULT);
            log.info("ES 批量删除向量成功，共删除 {} 条", ids.size());
        } catch (Exception e) {
            log.error("ES 批量删除向量失败", e);
            throw new RuntimeException("ES 批量删除向量失败", e);
        }
    }

    @Override
    public void removeAll(Filter filter) {
        // 简化实现：暂不支持过滤删除（与 Redis 版本一致）
        log.warn("暂不支持过滤删除操作");
    }


    public EmbeddingSearchResult<TextSegment> search(EmbeddingSearchRequest request, Filter filter) {
        // 简化实现：暂不支持过滤检索（与 Redis 版本一致）
        return search(request);
    }

    /**
     * 清空所有向量数据（与 Redis 版本 clear 方法对齐）
     */
    public void clear() {
        try {
            rebuildVectorIndex();
            log.info("ES 清空向量数据成功，已重建索引 {}", indexName);
        } catch (Exception e) {
            log.error("ES 清空向量数据失败", e);
            throw new RuntimeException("ES 清空向量数据失败", e);
        }
    }

    /**
     * 初始化 ES 向量索引（适配 7.12.1，向量维度 768）
     */
    private void createVectorIndex() {
        try {
            XContentBuilder mappings = XContentFactory.jsonBuilder()
                    .startObject()
                    .startObject("mappings")
                    .startObject("properties")
                    // 向量字段（与 text-embedding-v4 维度严格对齐 768）
                    .startObject(FIELD_VECTOR)
                    .field("type", "dense_vector")
                    .field("dims", TARGET_VECTOR_DIMS)
                    .field("index", true)
                    .field("similarity", "cosine")
                    .endObject()
                    // 文本内容字段（标准分词器）
                    .startObject(FIELD_CONTENT)
                    .field("type", "text")
                    .field("analyzer", "standard")
                    .endObject()
                    .endObject()
                    .endObject()
                    .endObject();

            CreateIndexRequest request = new CreateIndexRequest(indexName);
            request.source(mappings);
            esClient.indices().create(request, RequestOptions.DEFAULT);
            log.info("ES 向量索引 {} 创建成功（维度：{}）", indexName, TARGET_VECTOR_DIMS);
        } catch (Exception e) {
            log.error("ES 创建向量索引失败", e);
            throw new RuntimeException("ES 创建向量索引失败", e);
        }
    }

    /**
     * 按元数据删除ES中的向量
     * @param key 元数据键
     * @param value 元数据值
     */
    public void deleteByMetadata(String key, String value) {
        try {
            DeleteByQueryRequest request = new DeleteByQueryRequest(indexName);
            request.setQuery(QueryBuilders.termQuery("metadata." + key + ".keyword", value));
            esClient.deleteByQuery(request, RequestOptions.DEFAULT);
        } catch (Exception e) {
            log.error("按元数据删除ES向量失败：key={}, value={}", key, value, e);
            throw new RuntimeException(e);
        }
    }
}