package com.agenticsre.swarm.agent;

public enum ProblemSubcategory {
    // Database subcategories
    DATABASE_TIMEOUT("database_timeout", "Database connection timeout"),
    DATABASE_CONNECTION_FAIL("database_connection_fail", "Database connection failure"),
    DATABASE_QUERY_ERROR("database_query_error", "Database query error"),
    DATABASE_DEADLOCK("database_deadlock", "Database deadlock"),
    DATABASE_PERFORMANCE("database_performance", "Database performance issue"),
    
    // Network subcategories
    NETWORK_DNS_FAILURE("network_dns_failure", "DNS resolution failure"),
    NETWORK_FIREWALL_BLOCK("network_firewall_block", "Firewall blocking connection"),
    NETWORK_LATENCY("network_latency", "High network latency"),
    NETWORK_PACKET_LOSS("network_packet_loss", "Network packet loss"),
    NETWORK_CONNECTION_REFUSED("network_connection_refused", "Connection refused"),
    
    // Application subcategories
    APPLICATION_NULL_POINTER("application_null_pointer", "Null pointer exception"),
    APPLICATION_OUT_OF_MEMORY("application_out_of_memory", "Out of memory error"),
    APPLICATION_LOGIC_ERROR("application_logic_error", "Application logic error"),
    APPLICATION_EXCEPTION("application_exception", "General application exception"),
    APPLICATION_TIMEOUT("application_timeout", "Application timeout"),
    
    // Infrastructure subcategories
    INFRASTRUCTURE_CPU_HIGH("infrastructure_cpu_high", "High CPU usage"),
    INFRASTRUCTURE_MEMORY_EXHAUSTED("infrastructure_memory_exhausted", "Memory exhausted"),
    INFRASTRUCTURE_DISK_FULL("infrastructure_disk_full", "Disk full"),
    INFRASTRUCTURE_SERVER_DOWN("infrastructure_server_down", "Server down"),
    INFRASTRUCTURE_RESOURCE_LIMIT("infrastructure_resource_limit", "Resource limit reached"),
    
    // Security subcategories
    SECURITY_AUTH_FAILURE("security_auth_failure", "Authentication failure"),
    SECURITY_AUTHORIZATION_ERROR("security_authorization_error", "Authorization error"),
    SECURITY_ATTACK("security_attack", "Security attack detected"),
    SECURITY_CERTIFICATE_ERROR("security_certificate_error", "Certificate error"),
    
    // External subcategories
    EXTERNAL_API_FAILURE("external_api_failure", "External API failure"),
    EXTERNAL_SERVICE_DOWN("external_service_down", "External service down"),
    EXTERNAL_RATE_LIMIT("external_rate_limit", "External rate limit exceeded"),
    
    // Unknown
    UNKNOWN("unknown", "Unknown subcategory");

    private final String code;
    private final String description;

    ProblemSubcategory(String code, String description) {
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
