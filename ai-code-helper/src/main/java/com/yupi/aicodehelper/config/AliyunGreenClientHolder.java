package com.yupi.aicodehelper.config;

import com.aliyun.green20220302.Client;

/**
 * 静态持有者，供 langchain4j 反射实例化的 guardrail 获取 Green 客户端
 */
public class AliyunGreenClientHolder {

    private static volatile Client client;

    public static void setClient(Client c) {
        client = c;
    }

    public static Client getClient() {
        return client;
    }
}
