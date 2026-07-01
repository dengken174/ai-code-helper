package com.yupi.aicodehelper.ai.guardrail;

import com.aliyun.green20220302.Client;
import com.aliyun.green20220302.models.TextModerationPlusRequest;
import com.aliyun.green20220302.models.TextModerationPlusResponse;
import com.aliyun.green20220302.models.TextModerationPlusResponseBody;
import com.aliyun.green20220302.models.TextModerationPlusResponseBody.TextModerationPlusResponseBodyData;
import com.aliyun.green20220302.models.TextModerationPlusResponseBody.TextModerationPlusResponseBodyDataAdvice;
import com.yupi.aicodehelper.config.AliyunGreenClientHolder;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrailResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SafeInputGuardrailTest {

    private final SafeInputGuardrail guardrail = new SafeInputGuardrail();

    @BeforeEach
    void setUp() {
        AliyunGreenClientHolder.setClient(null);
    }

    @AfterEach
    void tearDown() {
        AliyunGreenClientHolder.setClient(null);
    }

    @Test
    void shouldPassNormalInput() {
        InputGuardrailResult result = guardrail.validate(UserMessage.from("hello world"));
        assertFalse(result.isFatal(), "Normal input should pass");
    }

    @Test
    void shouldPassChineseInput() {
        InputGuardrailResult result = guardrail.validate(UserMessage.from("你好，请帮我学Java"));
        assertFalse(result.isFatal(), "Chinese input should pass");
    }

    @Test
    void shouldBlockWhenAdviceSaysBlock() throws Exception {
        Client mockClient = mock(Client.class);

        TextModerationPlusResponseBodyDataAdvice advice = new TextModerationPlusResponseBodyDataAdvice();
        advice.setAnswer("block");
        advice.setHitLabel("abuse");
        advice.setHitLibName("default_blacklist");

        TextModerationPlusResponseBodyData data = new TextModerationPlusResponseBodyData();
        data.setAdvice(List.of(advice));

        TextModerationPlusResponseBody body = new TextModerationPlusResponseBody();
        body.setCode(200);
        body.setData(data);

        TextModerationPlusResponse response = new TextModerationPlusResponse();
        response.setStatusCode(200);
        response.setBody(body);

        when(mockClient.textModerationPlus(any(TextModerationPlusRequest.class)))
                .thenReturn(response);
        AliyunGreenClientHolder.setClient(mockClient);

        InputGuardrailResult result = guardrail.validate(UserMessage.from("some bad content"));
        assertTrue(result.isFatal(), "Should block when advice says block");
    }

    @Test
    void shouldPassCleanContentViaApi() throws Exception {
        Client mockClient = mock(Client.class);

        TextModerationPlusResponseBodyData data = new TextModerationPlusResponseBodyData();

        TextModerationPlusResponseBody body = new TextModerationPlusResponseBody();
        body.setCode(200);
        body.setData(data);

        TextModerationPlusResponse response = new TextModerationPlusResponse();
        response.setStatusCode(200);
        response.setBody(body);

        when(mockClient.textModerationPlus(any(TextModerationPlusRequest.class)))
                .thenReturn(response);
        AliyunGreenClientHolder.setClient(mockClient);

        InputGuardrailResult result = guardrail.validate(UserMessage.from("hello"));
        assertFalse(result.isFatal(), "Clean content should pass");
    }

    @Test
    void shouldBypassWhenClientNotInitialized() {
        AliyunGreenClientHolder.setClient(null);
        InputGuardrailResult result = guardrail.validate(UserMessage.from("kill and evil"));
        assertFalse(result.isFatal(), "Should bypass when Green client is not available");
    }

    @Test
    void shouldPassWhenAdviceSaysReview() throws Exception {
        Client mockClient = mock(Client.class);

        TextModerationPlusResponseBodyDataAdvice advice = new TextModerationPlusResponseBodyDataAdvice();
        advice.setAnswer("review");
        advice.setHitLabel("ad");
        advice.setHitLibName("ad_lib");

        TextModerationPlusResponseBodyData data = new TextModerationPlusResponseBodyData();
        data.setAdvice(List.of(advice));

        TextModerationPlusResponseBody body = new TextModerationPlusResponseBody();
        body.setCode(200);
        body.setData(data);

        TextModerationPlusResponse response = new TextModerationPlusResponse();
        response.setStatusCode(200);
        response.setBody(body);

        when(mockClient.textModerationPlus(any(TextModerationPlusRequest.class)))
                .thenReturn(response);
        AliyunGreenClientHolder.setClient(mockClient);

        InputGuardrailResult result = guardrail.validate(UserMessage.from("some ad text"));
        assertFalse(result.isFatal(), "Review advice should not block, just log");
    }
}
