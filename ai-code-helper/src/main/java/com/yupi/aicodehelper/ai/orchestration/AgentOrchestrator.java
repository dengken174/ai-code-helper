package com.yupi.aicodehelper.ai.orchestration;

import com.yupi.aicodehelper.ai.agent.*;
import com.yupi.aicodehelper.ai.dto.ReActEvent;
import com.yupi.aicodehelper.entity.SkillConfig;
import com.yupi.aicodehelper.service.ConversationStatsService;
import com.yupi.aicodehelper.utils.UserHolder;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Map;

@Slf4j
@Service
public class AgentOrchestrator {

    private final ChatModel chatModel;
    private final Map<AgentType, AgentService> agentServices;
    private final SkillRegistry skillRegistry;
    private final ConversationStatsService conversationStatsService;

    public AgentOrchestrator(ChatModel myQwenChatModel,
                             Map<AgentType, AgentService> agentServices,
                             SkillRegistry skillRegistry,
                             ConversationStatsService conversationStatsService) {
        this.chatModel = myQwenChatModel;
        this.agentServices = agentServices;
        this.skillRegistry = skillRegistry;
        this.conversationStatsService = conversationStatsService;
    }

    /**
     * 内置 Agent + AUTO 路由
     */
    public Flux<ReActEvent> execute(int memoryId, String message, AgentType agentType) {
        return Flux.defer(() -> {
            // AUTO 模式：先尝试匹配用户 Skill
            if (agentType == AgentType.AUTO) {
                Long matchedSkill = matchUserSkill(message);
                if (matchedSkill != null) {
                    log.info("AUTO matched user skill id={}", matchedSkill);
                    return executeWithSkill(memoryId, message, matchedSkill);
                }
            }

            AgentType targetAgent = resolveAgent(agentType, message);
            log.info("Agent routing: {} -> {}", agentType.getKey(), targetAgent.getKey());

            AgentService service = agentServices.get(targetAgent);
            if (service == null) {
                return Flux.just(ReActEvent.error("Unknown agent: " + targetAgent));
            }
            return streamService(service, memoryId, message);
        });
    }

    /**
     * 使用用户自定义 Skill
     */
    public Flux<ReActEvent> executeWithSkill(int memoryId, String message, Long skillId) {
        return Flux.defer(() -> {
            AgentService service = skillRegistry.get(skillId);
            if (service == null) {
                return Flux.just(ReActEvent.error("Skill not found or disabled: " + skillId));
            }
            SkillConfig cfg = skillRegistry.getMeta(skillId);
            log.info("Using skill: id={} name={}", skillId, cfg != null ? cfg.getName() : "unknown");
            return streamService(service, memoryId, message);
        });
    }

    private Flux<ReActEvent> streamService(AgentService service, int memoryId, String message) {
        return service.chat(memoryId, message)
                .map(ReActEvent::answer)
                .onErrorResume(e -> {
                    log.error("Agent execution error", e);
                    conversationStatsService.incrementErrorCount();
                    return Flux.just(ReActEvent.error(e.getMessage()));
                });
    }

    // ======================== Skill 匹配 ========================

    /** 在用户 Skill 中做关键词匹配，返回 skillId 或 null */
    private Long matchUserSkill(String message) {
        try {
            Long userId = getCurrentUserId();
            if (userId == null) return null;
            String lower = message.toLowerCase();
            for (SkillConfig cfg : skillRegistry.allMetas()) {
                if (!cfg.getUserId().equals(userId)) continue;
                String name = cfg.getName();
                if (name != null && name.length() >= 2 && lower.contains(name.toLowerCase())) {
                    log.info("Skill name match: skillId={} name={}", cfg.getId(), name);
                    return cfg.getId();
                }
                String desc = cfg.getDescription();
                if (desc != null && desc.length() >= 3 && lower.contains(desc.toLowerCase())) {
                    log.info("Skill desc match: skillId={} name={}", cfg.getId(), cfg.getName());
                    return cfg.getId();
                }
            }
        } catch (Exception e) {
            log.warn("Skill keyword matching error", e);
        }
        return null;
    }

    // ======================== 路由逻辑 ========================

    private static final String[] INTERVIEW_KEYWORDS = {
            "面试", "简历", "求职", "招聘", "offer", "薪资", "职业规划"
    };
    private static final String[] RESEARCH_KEYWORDS = {
            "搜索", "查找", "查一下", "github", "开源", "对比", "比较一下", "文档"
    };
    private static final String[] CODING_KEYWORDS = {
            "运行", "执行", "代码", "编程", "调试", "bug", "报错", "函数", "算法", "数据结构"
    };

    private AgentType resolveAgent(AgentType requested, String message) {
        if (requested != AgentType.AUTO) {
            return requested;
        }
        AgentType keywordResult = keywordRoute(message);
        if (keywordResult != null) {
            log.info("Keyword routing: {}", keywordResult.getKey());
            return keywordResult;
        }
        return llmRoute(message);
    }

    private AgentType keywordRoute(String message) {
        String lower = message.toLowerCase();
        for (String kw : INTERVIEW_KEYWORDS) {
            if (lower.contains(kw)) return AgentType.INTERVIEW_COACH;
        }
        for (String kw : RESEARCH_KEYWORDS) {
            if (lower.contains(kw)) return AgentType.RESEARCHER;
        }
        for (String kw : CODING_KEYWORDS) {
            if (lower.contains(kw)) return AgentType.CODING_TUTOR;
        }
        return null;
    }

    private AgentType llmRoute(String message) {
        try {
            ChatResponse response = chatModel.chat(
                    SystemMessage.from(SupervisorPrompt.PROMPT),
                    UserMessage.from(message));
            String result = response.aiMessage().text().trim().toLowerCase();

            if (result.contains("interview")) return AgentType.INTERVIEW_COACH;
            if (result.contains("research")) return AgentType.RESEARCHER;
            return AgentType.CODING_TUTOR;
        } catch (Exception e) {
            log.error("Supervisor routing error", e);
            return AgentType.CODING_TUTOR;
        }
    }

    private Long getCurrentUserId() {
        try {
            var user = UserHolder.getUser();
            return user != null ? user.getId() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
