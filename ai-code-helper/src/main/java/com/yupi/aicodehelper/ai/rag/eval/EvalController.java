package com.yupi.aicodehelper.ai.rag.eval;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.Query;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/rag/eval")
public class EvalController {

    private final ContentRetriever codingRetriever;
    private final ContentRetriever interviewRetriever;
    private final ContentRetriever researchRetriever;
    private final ChatModel chatModel;

    public EvalController(
            @Qualifier("codingContentRetriever") ContentRetriever codingRetriever,
            @Qualifier("interviewContentRetriever") ContentRetriever interviewRetriever,
            @Qualifier("researchContentRetriever") ContentRetriever researchRetriever,
            ChatModel myQwenChatModel) {
        this.codingRetriever = codingRetriever;
        this.interviewRetriever = interviewRetriever;
        this.researchRetriever = researchRetriever;
        this.chatModel = myQwenChatModel;
    }

    @GetMapping("/query")
    public Map<String, Object> query(
            @RequestParam String question,
            @RequestParam(defaultValue = "coding") String agentType) {

        ContentRetriever retriever = switch (agentType) {
            case "interview" -> interviewRetriever;
            case "research" -> researchRetriever;
            default -> codingRetriever;
        };

        // 1. RAG 检索
        List<Content> contents = retriever.retrieve(Query.from(question));
        List<String> contexts = contents.stream()
                .map(c -> c.textSegment().text())
                .toList();

        // 2. 用 LLM 生成答案
        String answer = chatModel.chat(
                SystemMessage.from("你是一个专业的编程助手。请根据提供的参考资料回答问题。如果参考资料不足，就用自己的知识回答。请用中文回答。"),
                SystemMessage.from("参考资料：\n" + String.join("\n---\n", contexts)),
                UserMessage.from(question)
        ).aiMessage().text();

        // 3. 返回
        Map<String, Object> result = new HashMap<>();
        result.put("question", question);
        result.put("contexts", contexts);
        result.put("answer", answer);
        return result;
    }
}
