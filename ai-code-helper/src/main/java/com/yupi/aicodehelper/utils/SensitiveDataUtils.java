package com.yupi.aicodehelper.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 敏感信息脱敏工具类（纯JDK实现，无第三方依赖）
 * 支持手机号、邮箱、身份证号、银行卡号等常见敏感数据脱敏
 */
public class SensitiveDataUtils {

    /**
     * 通用脱敏方法：自动识别内容中的敏感信息并脱敏
     * @param content 原始内容
     * @return 脱敏后的内容
     */
    public static String desensitize(String content) {
        // 替换 StringUtils.isBlank() → JDK原生判断
        if (content == null || content.trim().isEmpty()) {
            return content;
        }
        // 1. 脱敏手机号（11位手机号，中间4位替换为****）
        content = desensitizeMobile(content);
        // 2. 脱敏邮箱（前缀保留前2位，@后保留域名）
        content = desensitizeEmail(content);
        // 3. 脱敏身份证号（18位保留前6后4，15位保留前6后3）
        content = desensitizeIdCard(content);
        // 4. 脱敏银行卡号（保留前6后4，中间替换为****）
        content = desensitizeBankCard(content);
        return content;
    }

    /**
     * 手机号脱敏
     * 规则：13812345678 → 138****5678
     */
    private static String desensitizeMobile(String content) {
        String regex = "(1[3-9]\\d{9})";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(content);
        while (matcher.find()) {
            String mobile = matcher.group(1);
            String maskedMobile = mobile.substring(0, 3) + "****" + mobile.substring(7);
            content = content.replace(mobile, maskedMobile);
        }
        return content;
    }

    /**
     * 邮箱脱敏
     * 规则：zhangsan@163.com → zhangs***@163.com
     */
    private static String desensitizeEmail(String content) {
        String regex = "([a-zA-Z0-9._-]+)@([a-zA-Z0-9._-]+\\.[a-zA-Z0-9._-]+)";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(content);
        while (matcher.find()) {
            String prefix = matcher.group(1); // 邮箱前缀
            String suffix = matcher.group(2); // 邮箱域名
            String maskedPrefix;
            // 替换 StringUtils.length() → 原生length()
            if (prefix.length() <= 2) {
                maskedPrefix = prefix + "***";
            } else {
                maskedPrefix = prefix.substring(0, 2) + "***";
            }
            String maskedEmail = maskedPrefix + "@" + suffix;
            content = content.replace(matcher.group(0), maskedEmail);
        }
        return content;
    }

    /**
     * 身份证号脱敏
     * 规则：18位 → 前6位 + **** + 后4位；15位 → 前6位 + **** + 后3位
     */
    private static String desensitizeIdCard(String content) {
        // 18位身份证正则
        String regex18 = "(\\d{6})\\d{8}(\\d{4})";
        // 15位身份证正则
        String regex15 = "(\\d{6})\\d{6}(\\d{3})";

        // 处理18位身份证
        Pattern pattern18 = Pattern.compile(regex18);
        Matcher matcher18 = pattern18.matcher(content);
        while (matcher18.find()) {
            String maskedIdCard = matcher18.group(1) + "********" + matcher18.group(2);
            content = content.replace(matcher18.group(0), maskedIdCard);
        }

        // 处理15位身份证
        Pattern pattern15 = Pattern.compile(regex15);
        Matcher matcher15 = pattern15.matcher(content);
        while (matcher15.find()) {
            String maskedIdCard = matcher15.group(1) + "******" + matcher15.group(2);
            content = content.replace(matcher15.group(0), maskedIdCard);
        }
        return content;
    }

    /**
     * 银行卡号脱敏
     * 规则：保留前6位和后4位，中间替换为****
     */
    private static String desensitizeBankCard(String content) {
        String regex = "(\\d{6})\\d{9,15}(\\d{4})";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(content);
        while (matcher.find()) {
            String maskedBankCard = matcher.group(1) + "****" + matcher.group(2);
            content = content.replace(matcher.group(0), maskedBankCard);
        }
        return content;
    }

    // 测试方法（可选）
    public static void main(String[] args) {
        String testContent = "我的手机号是13812345678，邮箱是zhangsan@163.com，身份证号110101199001011234，银行卡号6222021234567890123";
        String result = desensitize(testContent);
        System.out.println("脱敏前：" + testContent);
        System.out.println("脱敏后：" + result);
    }
}