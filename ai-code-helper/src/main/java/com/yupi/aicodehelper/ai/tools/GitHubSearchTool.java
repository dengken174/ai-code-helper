package com.yupi.aicodehelper.ai.tools;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * GitHub 搜索工具 — 搜索开源项目、代码示例
 */
@Slf4j
public class GitHubSearchTool {

    private static final String GITHUB_API = "https://api.github.com";
    private static final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient client;
    private final String token;

    public GitHubSearchTool() {
        this(null);
    }

    public GitHubSearchTool(String token) {
        this(token, null, 0);
    }

    public GitHubSearchTool(String token, String proxyHost, int proxyPort) {
        this.token = token;
        HttpClient.Builder builder = HttpClient.newBuilder();
        if (proxyHost != null && !proxyHost.isEmpty() && proxyPort > 0) {
            builder.proxy(ProxySelector.of(new InetSocketAddress(proxyHost, proxyPort)));
        }
        this.client = builder.build();
    }

    @Tool(name = "searchGitHubRepos", value = """
            根据关键词搜索 GitHub 仓库。
            当用户询问开源项目示例、库、框架或真实代码实现时使用此工具。
            """
    )
    public String searchRepos(
            @P("搜索关键词，例如 'spring boot starter'、'java json parser'") String keyword) {
        try {
            String url = GITHUB_API + "/search/repositories?q=" +
                    java.net.URLEncoder.encode(keyword, "UTF-8") +
                    "&sort=stars&order=desc&per_page=5";

            String body = doGet(url);
            @SuppressWarnings("unchecked")
            Map<String, Object> result = mapper.readValue(body, Map.class);
            List<Map<String, Object>> items = (List<Map<String, Object>>) result.get("items");

            if (items == null || items.isEmpty()) {
                return "No repositories found for: " + keyword;
            }

            return items.stream()
                    .map(repo -> String.format("- %s (⭐%s) — %s\n  %s",
                            repo.get("full_name"),
                            repo.get("stargazers_count"),
                            repo.get("description") != null ? repo.get("description") : "no description",
                            repo.get("html_url")))
                    .collect(Collectors.joining("\n"));
        } catch (Exception e) {
            log.error("GitHub search error", e);
            return "Search error: " + e.getMessage();
        }
    }

    @Tool(name = "getRepoReadme", value = """
            获取 GitHub 仓库的 README.md 内容。
            用于了解项目功能和使用方法。
            """
    )
    public String getReadme(
            @P("仓库全名，例如 'spring-projects/spring-boot'") String fullName) {
        try {
            String url = GITHUB_API + "/repos/" + fullName + "/readme";
            String body = doGet(url);
            @SuppressWarnings("unchecked")
            Map<String, Object> result = mapper.readValue(body, Map.class);

            String downloadUrl = (String) result.get("download_url");
            if (downloadUrl == null) {
                return "README not found for: " + fullName;
            }

            HttpRequest request = buildGet(downloadUrl);
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String readme = response.body();
            if (readme.length() > 3000) {
                readme = readme.substring(0, 3000) + "\n...(truncated)";
            }
            return readme;
        } catch (Exception e) {
            log.error("README fetch error", e);
            return "Fetch error: " + e.getMessage();
        }
    }

    private String doGet(String url) throws Exception {
        HttpResponse<String> response = client.send(buildGet(url), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("HTTP " + response.statusCode() + ": " + response.body());
        }
        return response.body();
    }

    private HttpRequest buildGet(String url) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Accept", "application/vnd.github.v3+json")
                .header("User-Agent", "ai-code-helper")
                .GET();
        if (token != null && !token.isEmpty()) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder.build();
    }
}
