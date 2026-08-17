package com.agenticsre.swarm.agent;

public enum ProblemCategory {
    DATABASE("database", "Database-related issues"),
    NETWORK("network", "Network connectivity issues"),
    APPLICATION("application", "Application code errors"),
    INFRASTRUCTURE("infrastructure", "Server and infrastructure issues"),
    SECURITY("security", "Security and authentication issues"),
    EXTERNAL("external", "Third-party service failures"),
    UNKNOWN("unknown", "Unclassified issues");

    private final String code;
    private final String description;

    ProblemCategory(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }
}
