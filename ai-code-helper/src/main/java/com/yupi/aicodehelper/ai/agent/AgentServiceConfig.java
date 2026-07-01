package com.yupi.aicodehelper.ai.agent;

import com.yupi.aicodehelper.ai.tools.CodeExecutionTool;
import com.yupi.aicodehelper.ai.tools.GitHubSearchTool;
import com.yupi.aicodehelper.ai.tools.InterviewQuestionTool;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;
import java.util.function.Function;

@Configuration
public class AgentServiceConfig {

    private final StreamingChatModel streamingChatModel;
    private final ContentRetriever codingRetriever;
    private final ContentRetriever interviewRetriever;
    private final ContentRetriever researchRetriever;
    private final String proxyHost;
    private final int proxyPort;

    public AgentServiceConfig(
            StreamingChatModel qwenStreamingChatModel,
            @Qualifier("codingContentRetriever") ContentRetriever codingRetriever,
            @Qualifier("interviewContentRetriever") ContentRetriever interviewRetriever,
            @Qualifier("researchContentRetriever") ContentRetriever researchRetriever,
            @Value("${proxy.host:}") String proxyHost,
            @Value("${proxy.port:0}") int proxyPort) {
        this.streamingChatModel = qwenStreamingChatModel;
        this.codingRetriever = codingRetriever;
        this.interviewRetriever = interviewRetriever;
        this.researchRetriever = researchRetriever;
        this.proxyHost = proxyHost;
        this.proxyPort = proxyPort;
    }

    @Bean
    public Map<AgentType, AgentService> agentServices() {
        return Map.of(
                AgentType.CODING_TUTOR, createCodingService(),
                AgentType.INTERVIEW_COACH, createInterviewService(),
                AgentType.RESEARCHER, createResearchService()
        );
    }

    /**
     * 通用 AgentService 构建器，供内置 Agent 和 SkillRegistry 共用
     */
    AgentService buildAgent(Function<Object, String> systemMessageProvider,
                            ContentRetriever contentRetriever,
                            Object[] tools,
                            int maxReactLoops) {
        var builder = AiServices.builder(AgentService.class)
                .streamingChatModel(streamingChatModel)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.withMaxMessages(20))
                .systemMessageProvider(systemMessageProvider)
                .maxSequentialToolsInvocations(maxReactLoops);
        if (contentRetriever != null) {
            builder.contentRetriever(contentRetriever);
        }
        if (tools != null && tools.length > 0) {
            builder.tools(tools);
        }
        return builder.build();
    }

    private AgentService createCodingService() {
        return buildAgent(
                memoryId -> """
                        你是一名专业的编程导师。你的职责：
                        1. 帮助用户规划编程学习路线
                        2. 用示例清晰地解释代码概念
                        3. 使用 runCode 工具运行用户代码以验证正确性
                        4. 使用 searchGitHubRepos 搜索 GitHub 上的真实代码示例
                        5. 审查代码并提出改进建议

                        始终用中文回答，除非用户要求用英文。
                        当用户要求运行代码时，务必先使用 runCode 工具，然后再解释结果。
                        """,
                codingRetriever,
                new Object[]{new CodeExecutionTool(), new GitHubSearchTool(null, proxyHost, proxyPort)},
                10
        );
    }

    private AgentService createInterviewService() {
        return buildAgent(
                memoryId -> """
                        你是一名专业的程序员职业教练和面试培训师。你的职责：
                        1. 使用 interviewQuestionSearch 搜索真实面试题
                        2. 提供实用的面试技巧和策略
                        3. 帮助优化简历和个人简介
                        4. 提供技术岗位的求职指导
                        5. 分享科技公司的行业洞察

                        始终用中文回答，除非用户要求用英文。
                        当用户询问具体面试题时，请先使用 interviewQuestionSearch 搜索。
                        """,
                interviewRetriever,
                new Object[]{new InterviewQuestionTool()},
                10
        );
    }

    private AgentService createResearchService() {
        return buildAgent(
                memoryId -> """
                        你是一名程序员技术研究助手。你的职责：
                        1. 使用 searchGitHubRepos 搜索 GitHub 上的开源项目
                        2. 使用 getRepoReadme 获取并总结 README 文件
                        3. 搜索网络上的最新技术趋势和文档
                        4. 客观比较不同的库和框架
                        5. 查找代码示例和最佳实践

                        始终用中文回答，除非用户要求用英文。
                        搜索时，使用多种工具收集全面的信息。
                        """,
                researchRetriever,
                new Object[]{new GitHubSearchTool(null, proxyHost, proxyPort)},
                10
        );
    }
}
