package com.yupi.aicodehelper.ai.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReActEvent {

    public enum EventType { thought, action, observation, answer, error }

    private EventType type;
    private String content;
    private String toolName;
    private String toolInput;
    private String toolOutput;

    public static ReActEvent thought(String content) {
        ReActEvent e = new ReActEvent();
        e.type = EventType.thought;
        e.content = content;
        return e;
    }

    public static ReActEvent action(String toolName, String toolInput) {
        ReActEvent e = new ReActEvent();
        e.type = EventType.action;
        e.toolName = toolName;
        e.toolInput = toolInput;
        return e;
    }

    public static ReActEvent observation(String toolName, String output) {
        ReActEvent e = new ReActEvent();
        e.type = EventType.observation;
        e.toolName = toolName;
        e.toolOutput = output;
        return e;
    }

    public static ReActEvent answer(String content) {
        ReActEvent e = new ReActEvent();
        e.type = EventType.answer;
        e.content = content;
        return e;
    }

    public static ReActEvent error(String message) {
        ReActEvent e = new ReActEvent();
        e.type = EventType.error;
        e.content = message;
        return e;
    }

    // getters
    public EventType getType() { return type; }
    public String getContent() { return content; }
    public String getToolName() { return toolName; }
    public String getToolInput() { return toolInput; }
    public String getToolOutput() { return toolOutput; }
}
