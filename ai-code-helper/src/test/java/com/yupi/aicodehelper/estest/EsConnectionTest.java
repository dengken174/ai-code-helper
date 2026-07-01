package com.yupi.aicodehelper.estest;

import org.elasticsearch.client.Request;
import org.elasticsearch.client.Response;
import org.elasticsearch.client.RestHighLevelClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;

@SpringBootTest
public class EsConnectionTest {

    // 注入 ES 客户端（来自 EsConfig 配置类）
    @Autowired
    private RestHighLevelClient esClient;

    @Test
    public void testClientConnection() {
        // 1. 验证客户端 Bean 是否创建成功
        if (esClient == null) {
            System.err.println("❌ 失败：ES 客户端 Bean 未创建（配置类/依赖有问题）");
            return;
        }
        System.out.println("✅ 成功：ES 客户端 Bean 创建完成");

        // 2. 验证能否连接到 ES 服务器（调用 ES 健康检查接口）
        try {
            // 调用 ES 原生 API 检查集群健康状态
            Request request = new Request("GET", "/_cat/health?v");
            Response response = esClient.getLowLevelClient().performRequest(request);

            // 打印响应结果（验证连通性）
            System.out.println("✅ 成功：ES 服务器连接正常，响应状态码：" + response.getStatusLine().getStatusCode());
            System.out.println("ES 集群状态：" + new String(response.getEntity().getContent().readAllBytes()));
        } catch (IOException e) {
            System.err.println("❌ 失败：ES 服务器连接失败！原因：" + e.getMessage());
            e.printStackTrace();
        }
    }
}