package com.yupi.aicodehelper.ai.tools;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

/**
 * 代码执行工具 — 本地沙箱执行（Java / Python / JavaScript）
 */
@Slf4j
public class CodeExecutionTool {

    private static final Path WORK_DIR = Paths.get(System.getProperty("java.io.tmpdir"), "ai-code-exec");

    @Tool(name = "runCode", value = """
            在本地沙箱中执行代码并返回标准输出/错误输出。
            当用户要求运行、测试或验证代码片段时使用此工具。
            支持：java、python、javascript。
            对于 Java，请提供完整的类（包含 main 方法）。
            """
    )
    public String runCode(
            @P("编程语言：java、python 或 javascript") String language,
            @P("要执行的完整源代码") String code) {
        try {
            Files.createDirectories(WORK_DIR);
            return switch (language.toLowerCase()) {
                case "java" -> runJava(code);
                case "python", "py" -> runScript("python", ".py", code);
                case "javascript", "js" -> runScript("node", ".js", code);
                default -> "Unsupported language: " + language + ". Supported: java, python, javascript";
            };
        } catch (Exception e) {
            log.error("Code execution error", e);
            return "Execution error: " + e.getMessage();
        }
    }

    private String runJava(String code) throws Exception {
        String className = extractClassName(code);
        Path srcFile = WORK_DIR.resolve(className + ".java");
        Files.writeString(srcFile, code);

        // 编译
        Process compile = new ProcessBuilder("javac", srcFile.toString())
                .directory(WORK_DIR.toFile())
                .redirectErrorStream(true)
                .start();
        String compileOutput = readProcess(compile, 15);
        if (!compileOutput.isEmpty()) {
            return "Compile error:\n" + compileOutput;
        }

        // 运行
        Process run = new ProcessBuilder("java", className)
                .directory(WORK_DIR.toFile())
                .redirectErrorStream(true)
                .start();
        return readProcess(run, 10);
    }

    private String runScript(String cmd, String ext, String code) throws Exception {
        Path file = Files.createTempFile(WORK_DIR, "script", ext);
        Files.writeString(file, code);

        Process p = new ProcessBuilder(cmd, file.toString())
                .directory(WORK_DIR.toFile())
                .redirectErrorStream(true)
                .start();
        String result = readProcess(p, 10);
        return result.isEmpty() ? "(no output)" : result;
    }

    private String readProcess(Process p, int timeoutSec) throws Exception {
        p.waitFor(timeoutSec, TimeUnit.SECONDS);
        if (p.isAlive()) {
            p.destroyForcibly();
            return "(timeout after " + timeoutSec + "s)";
        }
        try (var is = p.getInputStream()) {
            String out = new String(is.readAllBytes());
            return out.trim();
        }
    }

    private String extractClassName(String code) {
        // 简单正则在 code 中提取 public class XXX
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("public\\s+class\\s+(\\w+)").matcher(code);
        if (m.find()) return m.group(1);
        m = java.util.regex.Pattern.compile("class\\s+(\\w+)").matcher(code);
        if (m.find()) return m.group(1);
        return "Main";
    }
}
