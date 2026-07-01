package com.yupi.aicodehelper.ai.mcp;

import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.http.HttpMcpTransport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class McpConfig {

    @Value("${bigmodel.api-key}")
    private String apiKey;

    @Bean
    public McpToolProvider mcpToolProvider() {
        // 智谱 Big Model - 网络搜索
        McpClient webSearchClient = new DefaultMcpClient.Builder()
                .key("webSearchClient")
                .transport(new HttpMcpTransport.Builder()
                        .sseUrl("https://open.bigmodel.cn/api/mcp/web_search/sse?Authorization=" + apiKey)
                        .logRequests(true)
                        .logResponses(true)
                        .build())
                .build();

        return McpToolProvider.builder()
                .mcpClients(List.of(webSearchClient))
                .build();
    }
}
