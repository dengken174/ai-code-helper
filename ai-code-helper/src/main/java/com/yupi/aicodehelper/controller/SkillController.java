package com.yupi.aicodehelper.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yupi.aicodehelper.config.CustomEsEmbeddingStore;
import com.yupi.aicodehelper.entity.RagDocument;
import com.yupi.aicodehelper.entity.SkillConfig;
import com.yupi.aicodehelper.mapper.RagDocumentMapper;
import com.yupi.aicodehelper.service.SkillService;
import com.yupi.aicodehelper.utils.JwtTokenUtil;
import com.yupi.aicodehelper.utils.UserHolder;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/skill")
public class SkillController {

    @Autowired
    private SkillService skillService;
    @Autowired
    private RagDocumentMapper ragDocumentMapper;
    @Autowired
    private EmbeddingModel qwenEmbeddingModel;
    @Autowired
    private RestHighLevelClient esClient;
    @Autowired
    private JwtTokenUtil jwtTokenUtil;
    @Autowired
    private com.yupi.aicodehelper.service.UserService userService;
    @Autowired(required = false)
    private jakarta.servlet.http.HttpServletRequest request;

    // ======================== Skill CRUD ========================

    @GetMapping
    public List<SkillConfig> list() {
        Long userId = currentUserId();
        return skillService.list(new LambdaQueryWrapper<SkillConfig>()
                .eq(SkillConfig::getUserId, userId)
                .orderByDesc(SkillConfig::getUpdateTime));
    }

    @GetMapping("/{id}")
    public SkillConfig get(@PathVariable Long id) {
        SkillConfig cfg = skillService.getById(id);
        checkOwnership(cfg);
        return cfg;
    }

    @PostMapping
    public SkillConfig create(@RequestBody SkillConfig cfg) {
        return skillService.create(cfg);
    }

    @PutMapping("/{id}")
    public SkillConfig update(@PathVariable Long id, @RequestBody SkillConfig cfg) {
        cfg.setId(id);
        return skillService.update(cfg);
    }

    @DeleteMapping("/{id}")
    public String delete(@PathVariable Long id) {
        skillService.deleteSkill(id);
        return "ok";
    }

    // ======================== Document Management ========================

    @GetMapping("/{skillId}/docs")
    public List<RagDocument> listDocs(@PathVariable Long skillId) {
        checkSkillOwnership(skillId);
        return ragDocumentMapper.selectList(new LambdaQueryWrapper<RagDocument>()
                .eq(RagDocument::getAgentType, "skill:" + skillId)
                .orderByDesc(RagDocument::getCreateTime));
    }

    @PostMapping("/{skillId}/docs")
    public RagDocument addDoc(@PathVariable Long skillId,
                              @RequestParam String title,
                              @RequestParam String content) {
        checkSkillOwnership(skillId);

        RagDocument doc = new RagDocument();
        doc.setTitle(title);
        doc.setContent(content);
        doc.setAgentType("skill:" + skillId);
        doc.setSourceType("MANUAL");
        doc.setSegmentCount(0);
        doc.setEmbeddingStatus(0);
        doc.setIsEnabled(1);
        doc.setCreateTime(LocalDateTime.now());
        doc.setUpdateTime(LocalDateTime.now());
        ragDocumentMapper.insert(doc);

        // 向量化
        embedDoc(skillId, doc);
        return doc;
    }

    @PostMapping("/{skillId}/docs/upload")
    public RagDocument uploadDoc(@PathVariable Long skillId,
                                 @RequestParam String title,
                                 @RequestParam MultipartFile file) throws IOException {
        checkSkillOwnership(skillId);
        String content = new String(file.getBytes(), StandardCharsets.UTF_8);

        RagDocument doc = new RagDocument();
        doc.setTitle(title);
        doc.setContent(content);
        doc.setAgentType("skill:" + skillId);
        doc.setSourceType("FILE");
        doc.setSourcePath(file.getOriginalFilename());
        doc.setSegmentCount(0);
        doc.setEmbeddingStatus(0);
        doc.setIsEnabled(1);
        doc.setCreateTime(LocalDateTime.now());
        doc.setUpdateTime(LocalDateTime.now());
        ragDocumentMapper.insert(doc);

        embedDoc(skillId, doc);
        return doc;
    }

    @DeleteMapping("/{skillId}/docs/{docId}")
    public String deleteDoc(@PathVariable Long skillId, @PathVariable Long docId) {
        checkSkillOwnership(skillId);
        RagDocument doc = ragDocumentMapper.selectById(docId);
        if (doc != null && doc.getAgentType().equals("skill:" + skillId)) {
            ragDocumentMapper.deleteById(docId);
        }
        return "ok";
    }

    // ======================== helpers ========================

    private void embedDoc(Long skillId, RagDocument doc) {
        try {
            String indexName = "ai_code_helper_skill_" + skillId;
            CustomEsEmbeddingStore store = new CustomEsEmbeddingStore(esClient, indexName);
            store.init();

            Metadata metadata = new Metadata();
            metadata.put("docId", String.valueOf(doc.getId()));
            metadata.put("title", doc.getTitle());

            TextSegment segment = TextSegment.from(doc.getContent(), metadata);
            store.add(qwenEmbeddingModel.embed(segment).content(), segment);

            doc.setSegmentCount(1);
            doc.setEmbeddingStatus(1);
            doc.setEmbeddingTime(LocalDateTime.now());
            doc.setEmbeddingModel(qwenEmbeddingModel.getClass().getSimpleName());
            doc.setUpdateTime(LocalDateTime.now());
            ragDocumentMapper.updateById(doc);
        } catch (Exception e) {
            log.warn("Skill doc embedding failed for skillId={}, docId={}", skillId, doc.getId(), e);
        }
    }

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SkillController.class);

    private Long currentUserId() {
        var user = UserHolder.getUser();
        if (user != null) return user.getId();
        // Fallback: parse JWT from header
        if (request != null) {
            String auth = request.getHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                String username = jwtTokenUtil.getUsernameFromToken(auth.substring(7));
                var u = userService.getByUsername(username);
                if (u.isPresent()) return u.get().getId();
            }
        }
        throw new RuntimeException("Not logged in — please provide a valid JWT token");
    }

    private void checkOwnership(SkillConfig cfg) {
        if (cfg == null) throw new RuntimeException("Skill not found");
        if (!cfg.getUserId().equals(currentUserId())) throw new RuntimeException("Permission denied");
    }

    private void checkSkillOwnership(Long skillId) {
        SkillConfig cfg = skillService.getById(skillId);
        checkOwnership(cfg);
    }
}
