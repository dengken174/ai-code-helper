package com.yupi.aicodehelper.ai.agent;

public enum AgentType {
    AUTO("auto", "全能模式"),
    CODING_TUTOR("coding", "编程导师"),
    INTERVIEW_COACH("interview", "面试教练"),
    RESEARCHER("research", "研究员");

    private final String key;
    private final String label;

    AgentType(String key, String label) {
        this.key = key;
        this.label = label;
    }

    public String getKey() { return key; }
    public String getLabel() { return label; }

    public static AgentType from(String key) {
        for (AgentType t : values()) {
            if (t.key.equalsIgnoreCase(key)) return t;
        }
        return AUTO;
    }
}
