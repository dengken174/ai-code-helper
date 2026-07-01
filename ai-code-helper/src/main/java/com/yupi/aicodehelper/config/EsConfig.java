package com.yupi.aicodehelper.config;

import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 原生 ES 客户端配置（无需 spring-data-elasticsearch，避免依赖冲突）
 */
@Configuration
public class EsConfig {

    // http://192.168.88.132:9200）
    @Value("${spring.elasticsearch.rest.uris}")
    private String esUris;

    @Bean
    public RestHighLevelClient restHighLevelClient() {
        // 解析 ES 地址（提取 IP 和端口）
        String[] uriParts = esUris.replace("http://", "").split(":");
        String host = uriParts[0]; // 192.168.88.132
        int port = Integer.parseInt(uriParts[1]); // 9200

        // 原生方式创建 ES 客户端
        return new RestHighLevelClient(
                RestClient.builder(new HttpHost(host, port, "http"))
        );
    }
}