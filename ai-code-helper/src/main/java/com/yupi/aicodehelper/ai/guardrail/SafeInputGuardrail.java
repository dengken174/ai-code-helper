package com.yupi.aicodehelper.ai.guardrail;

import cn.hutool.json.JSONUtil;
import com.aliyun.green20220302.Client;
import com.aliyun.green20220302.models.TextModerationPlusRequest;
import com.aliyun.green20220302.models.TextModerationPlusResponse;
import com.aliyun.green20220302.models.TextModerationPlusResponseBody;
import com.aliyun.green20220302.models.TextModerationPlusResponseBody.TextModerationPlusResponseBodyData;
import com.aliyun.green20220302.models.TextModerationPlusResponseBody.TextModerationPlusResponseBodyDataAdvice;
import com.yupi.aicodehelper.config.AliyunGreenClientHolder;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
public class SafeInputGuardrail implements InputGuardrail {

    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        Client client = AliyunGreenClientHolder.getClient();
        if (client == null) {
            log.warn("Aliyun Green client not initialized, guardrail bypassed");
            return success();
        }

        String text = userMessage.singleText();
        if (text == null || text.isBlank()) {
            return success();
        }

        try {
            TextModerationPlusRequest request = new TextModerationPlusRequest();
            request.setService("query_security_check");
            request.setServiceParameters(JSONUtil.toJsonStr(Map.of("content", text)));

            TextModerationPlusResponse response = client.textModerationPlus(request);

            if (response.getStatusCode() == null || response.getStatusCode() != 200) {
                log.warn("Aliyun Green HTTP status: {}", response.getStatusCode());
                return success();
            }

            TextModerationPlusResponseBody body = response.getBody();
            if (body == null || body.getCode() == null || body.getCode() != 200) {
                log.warn("Aliyun Green response code: {}", body != null ? body.getCode() : "null");
                return success();
            }

            TextModerationPlusResponseBodyData data = body.getData();
            if (data == null) {
                return success();
            }

            // 检查处置建议：block → 拦截，review → 告警后放行
            List<TextModerationPlusResponseBodyDataAdvice> adviceList = data.getAdvice();
            if (adviceList != null) {
                List<String> blocks = adviceList.stream()
                        .filter(a -> "block".equalsIgnoreCase(a.getAnswer()))
                        .map(a -> a.getHitLabel() + " (" + a.getHitLibName() + ")")
                        .collect(Collectors.toList());

                if (!blocks.isEmpty()) {
                    log.info("Aliyun Green blocked input, violations: {}", blocks);
                    return fatal("Content moderation flagged: " + String.join(", ", blocks));
                }

                boolean hasReview = adviceList.stream()
                        .anyMatch(a -> "review".equalsIgnoreCase(a.getAnswer()));
                if (hasReview) {
                    log.info("Aliyun Green review advised: {}", adviceList);
                }
            }

            return success();

        } catch (Exception e) {
            log.error("Aliyun Green API call failed, guardrail bypassed", e);
            return success();
        }
    }
}
