package com.yupi.aicodehelper.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.aicodehelper.ai.agent.SkillRegistry;
import com.yupi.aicodehelper.entity.RagDocument;
import com.yupi.aicodehelper.entity.SkillConfig;
import com.yupi.aicodehelper.mapper.RagDocumentMapper;
import com.yupi.aicodehelper.mapper.SkillConfigMapper;
import com.yupi.aicodehelper.service.SkillService;
import com.yupi.aicodehelper.utils.UserHolder;
import java.time.LocalDateTime;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.action.admin.indices.delete.DeleteIndexRequest;
import org.elasticsearch.client.indices.GetIndexRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class SkillServiceImpl extends ServiceImpl<SkillConfigMapper, SkillConfig> implements SkillService {

    @Autowired
    private SkillRegistry skillRegistry;

    @Autowired
    private RagDocumentMapper ragDocumentMapper;

    @Autowired
    private RestHighLevelClient esClient;

    private Long currentUserId() {
        var user = UserHolder.getUser();
        if (user == null) throw new RuntimeException("Not logged in");
        return user.getId();
    }

    @Override
    @Transactional
    public SkillConfig create(SkillConfig cfg) {
        cfg.setUserId(currentUserId());
        if (cfg.getIsEnabled() == null) cfg.setIsEnabled(1);
        if (cfg.getIcon() == null) cfg.setIcon("Sparkles");
        if (cfg.getTemperature() == null) cfg.setTemperature(0.7);
        if (cfg.getMaxTokens() == null) cfg.setMaxTokens(2048);
        if (cfg.getMaxReactLoops() == null) cfg.setMaxReactLoops(5);
        if (cfg.getRagMaxResults() == null) cfg.setRagMaxResults(5);
        if (cfg.getRagMinScore() == null) cfg.setRagMinScore(0.5);
        if (cfg.getEnabledTools() == null) cfg.setEnabledTools("[]");
        cfg.setCreateTime(LocalDateTime.now());
        cfg.setUpdateTime(LocalDateTime.now());
        save(cfg);
        skillRegistry.reload(cfg);
        return cfg;
    }

    @Override
    @Transactional
    public SkillConfig update(SkillConfig cfg) {
        Long userId = currentUserId();
        SkillConfig existing = getById(cfg.getId());
        if (existing == null) throw new RuntimeException("Skill not found");
        if (!existing.getUserId().equals(userId)) throw new RuntimeException("Permission denied");
        cfg.setUserId(userId); // prevent overwrite
        updateById(cfg);
        // reload merged config
        SkillConfig merged = getById(cfg.getId());
        skillRegistry.reload(merged);
        return merged;
    }

    @Override
    @Transactional
    public void deleteSkill(Long id) {
        Long userId = currentUserId();
        SkillConfig existing = getById(id);
        if (existing == null) throw new RuntimeException("Skill not found");
        if (!existing.getUserId().equals(userId)) throw new RuntimeException("Permission denied");

        // 删除关联文档
        ragDocumentMapper.delete(new LambdaQueryWrapper<RagDocument>()
                .eq(RagDocument::getAgentType, "skill:" + id));

        // 删除 ES 索引
        String indexName = "ai_code_helper_skill_" + id;
        try {
            if (esClient.indices().exists(new GetIndexRequest(indexName),
                    org.elasticsearch.client.RequestOptions.DEFAULT)) {
                esClient.indices().delete(new DeleteIndexRequest(indexName),
                        org.elasticsearch.client.RequestOptions.DEFAULT);
                log.info("Deleted ES index: {}", indexName);
            }
        } catch (Exception e) {
            log.warn("Failed to delete ES index {}", indexName, e);
        }

        // 删除 skill 记录并清除缓存
        removeById(id);
        skillRegistry.remove(id);
        log.info("Skill deleted: id={}", id);
    }
}
