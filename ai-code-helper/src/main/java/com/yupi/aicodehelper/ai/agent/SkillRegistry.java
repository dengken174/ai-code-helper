package com.yupi.aicodehelper.ai.agent;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.aicodehelper.ai.tools.CodeExecutionTool;
import com.yupi.aicodehelper.ai.tools.GitHubSearchTool;
import com.yupi.aicodehelper.ai.tools.InterviewQuestionTool;
import com.yupi.aicodehelper.ai.rag.RagConfig;
import com.yupi.aicodehelper.entity.SkillConfig;
import com.yupi.aicodehelper.mapper.SkillConfigMapper;
import dev.langchain4j.rag.content.retriever.ContentRetriever;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class SkillRegistry {

    private final ConcurrentHashMap<Long, AgentService> cache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, SkillConfig> meta = new ConcurrentHashMap<>();
    private final ObjectMapper mapper = new ObjectMapper();

    private final SkillConfigMapper skillConfigMapper;
    private final AgentServiceConfig agentServiceConfig;
    private final RagConfig ragConfig;
    private final String proxyHost;
    private final int proxyPort;

    public SkillRegistry(SkillConfigMapper skillConfigMapper,
                         AgentServiceConfig agentServiceConfig,
                         RagConfig ragConfig,
                         @Value("${proxy.host:}") String proxyHost,
                         @Value("${proxy.port:0}") int proxyPort) {
        this.skillConfigMapper = skillConfigMapper;
        this.agentServiceConfig = agentServiceConfig;
        this.ragConfig = ragConfig;
        this.proxyHost = proxyHost;
        this.proxyPort = proxyPort;
    }

    @PostConstruct
    void init() {
        List<SkillConfig> all = skillConfigMapper.selectList(
                new LambdaQueryWrapper<SkillConfig>().eq(SkillConfig::getIsEnabled, 1));
        log.info("Loading {} enabled skills on startup", all.size());
        for (SkillConfig cfg : all) {
            try {
                buildAndCache(cfg);
            } catch (Exception e) {
                log.error("Failed to load skill id={} name={}", cfg.getId(), cfg.getName(), e);
            }
        }
    }

    // ======================== public API ========================

    public AgentService get(Long id) {
        return cache.get(id);
    }

    public SkillConfig getMeta(Long id) {
        return meta.get(id);
    }

    public Collection<SkillConfig> allMetas() {
        return meta.values();
    }

    public void reload(SkillConfig cfg) {
        evict(cfg.getId());
        if (cfg.getIsEnabled() == 1) {
            buildAndCache(cfg);
        }
    }

    public void remove(Long id) {
        evict(id);
    }

    // ======================== internal ========================

    private void buildAndCache(SkillConfig cfg) {
        ContentRetriever retriever = buildRetriever(cfg);
        Object[] tools = resolveTools(cfg.getEnabledTools());
        AgentService service = agentServiceConfig.buildAgent(
                memoryId -> cfg.getSystemPrompt(),
                retriever,
                tools,
                cfg.getMaxReactLoops() != null ? cfg.getMaxReactLoops() : 5);
        cache.put(cfg.getId(), service);
        meta.put(cfg.getId(), cfg);
        log.info("Skill id={} name={} loaded (tools={})", cfg.getId(), cfg.getName(),
                tools != null ? tools.length : 0);
    }

    private void evict(Long id) {
        cache.remove(id);
        meta.remove(id);
        log.info("Skill id={} evicted from registry", id);
    }

    private ContentRetriever buildRetriever(SkillConfig cfg) {
        String enabledTools = cfg.getEnabledTools();
        if (enabledTools == null || !enabledTools.contains("rag")) {
            return null;
        }
        try {
            String indexName = "ai_code_helper_skill_" + cfg.getId();
            int maxResults = cfg.getRagMaxResults() != null ? cfg.getRagMaxResults() : 5;
            double minScore = cfg.getRagMinScore() != null ? cfg.getRagMinScore() : 0.5;
            return ragConfig.getOrCreateSkillRetriever(indexName, maxResults, minScore);
        } catch (Exception e) {
            log.warn("Failed to build retriever for skill id={}, RAG disabled", cfg.getId(), e);
            return null;
        }
    }

    private Object[] resolveTools(String enabledToolsJson) {
        if (enabledToolsJson == null || enabledToolsJson.isEmpty() || "[]".equals(enabledToolsJson)) {
            return new Object[0];
        }
        try {
            List<String> toolNames = mapper.readValue(enabledToolsJson, new TypeReference<List<String>>() {});
            List<Object> tools = new ArrayList<>();
            for (String name : toolNames) {
                switch (name) {
                    case "runCode" -> tools.add(new CodeExecutionTool());
                    case "searchGitHubRepos", "getRepoReadme" ->
                            tools.add(new GitHubSearchTool(null, proxyHost, proxyPort));
                    case "interviewQuestionSearch" -> tools.add(new InterviewQuestionTool());
                    default -> log.warn("Unknown tool: {}", name);
                }
            }
            return tools.toArray();
        } catch (Exception e) {
            log.error("Failed to parse enabled_tools JSON: {}", enabledToolsJson, e);
            return new Object[0];
        }
    }
}
