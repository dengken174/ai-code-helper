package com.yupi.aicodehelper.ai.model;

import com.yupi.aicodehelper.common.PageResult;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 统一响应结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {
    private int code;
    private String message;
    private T data;

    // 成功响应
    public static <T> Result<T> success(T data, String message) {
        return new Result<>(200, message, data);
    }

    // 失败响应
    public static <T> Result<T> fail(String message) {
        return new Result<>(500, message, null);
    }


    public static Result<Map<String, Long>> success(Map<String, Long> stats) {
        return Result.success(stats, "success");
    }

    // 通用成功方法（支持任意类型）
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("操作成功");
        result.setData(data);
        return result;
    }
}