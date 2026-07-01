package com.yupi.aicodehelper.ai.agent;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.UserMessage;
import reactor.core.publisher.Flux;

/**
 * 多 Agent 统一接口，由 AiServices 自动管理 ReAct 循环 + 记忆 + 工具调用 + RAG。
 */
public interface AgentService {

    Flux<String> chat(@MemoryId int memoryId, @UserMessage String userMessage);
}
