package com.yupi.aicodehelper.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.aicodehelper.ai.AiCodeHelperService;
import com.yupi.aicodehelper.ai.agent.AgentType;
import com.yupi.aicodehelper.ai.dto.ReActEvent;
import com.yupi.aicodehelper.ai.orchestration.AgentOrchestrator;
import com.yupi.aicodehelper.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AiController {

    @Resource
    private AiCodeHelperService aiCodeHelperService;

    @Resource
    private AgentOrchestrator agentOrchestrator;

    @Resource
    private BCryptPasswordEncoder passwordEncoder;

    @Resource
    private UserService userService;

    private static final ObjectMapper mapper = new ObjectMapper();

    /**
     * 开发用：生成 BCrypt 密码哈希
     */
    @GetMapping("/hash-password")
    public Map<String, String> hashPassword(@RequestParam String password) {
        String hash = passwordEncoder.encode(password);
        return Map.of("password", password, "hash", hash);
    }

    /**
     * 新版本：ReAct Multi-Agent SSE 流式对话
     */
    @GetMapping(path = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chat(
            @RequestParam int memoryId,
            @RequestParam String message,
            @RequestParam(defaultValue = "auto") String agent) {

        Flux<ReActEvent> flux;
        if (agent.startsWith("skill:")) {
            Long skillId = Long.parseLong(agent.substring(6));
            flux = agentOrchestrator.executeWithSkill(memoryId, message, skillId);
        } else {
            AgentType agentType = AgentType.from(agent);
            flux = agentOrchestrator.execute(memoryId, message, agentType);
        }

        return flux.map(event -> {
                    try {
                        String json = mapper.writeValueAsString(event);
                        return ServerSentEvent.<String>builder()
                                .event(event.getType().name())
                                .data(json)
                                .build();
                    } catch (Exception e) {
                        return ServerSentEvent.<String>builder()
                                .event("error")
                                .data("{\"type\":\"error\",\"content\":\"" + e.getMessage() + "\"}")
                                .build();
                    }
                });
    }

    /**
     * 兼容旧接口：保留 POST 方式
     */
    @PostMapping(path = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chatPost(
            @RequestParam int memoryId,
            @RequestParam String message,
            @RequestParam(defaultValue = "auto") String agent) {
        return chat(memoryId, message, agent);
    }
}
