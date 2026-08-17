package com.agenticsre.swarm.workflow;

import org.bsc.langgraph4j.state.AgentState;
import java.util.*;

public class IncidentWorkflowState extends AgentState {
    
    // Original alert data
    private String alertId;
    private String alertTitle;
    private String alertDescription;
    private String errorCode;
    private String service;
    private String host;
    private String severity;
    private Map<String, Object> alertMetadata;
    
    // Router Agent output
    private String problemCategory; // e.g., "database", "network", "application"
    private String problemSubcategory; // e.g., "timeout", "connection_fail", "memory_leak"
    private String routerReasoning;
    
    // Investigator Agent output (RAG)
    private List<HistoricalIncident> similarIncidents;
    private String investigatorSummary;
    private List<String> relevantRunbooks;
    
    // Diagnostic Agent output
    private String diagnosis;
    private String rootCause;
    private String diagnosticReasoning;
    private Map<String, Object> diagnosticMetrics;
    
    // Remediation Agent output
    private String proposedFix;
    private List<String> fixCommands;
    private String remediationReasoning;
    private String riskLevel;
    
    // Guardrails Agent output
    private boolean guardrailsPassed;
    private List<String> safetyViolations;
    private String guardrailsReasoning;
    
    // Workflow tracking
    private String currentAgent;
    private String workflowStatus; // "in_progress", "awaiting_approval", "completed", "failed"
    private List<String> executionLog;
    private String errorMessage;
    
    // Approval tracking
    private boolean requiresApproval;
    private boolean approved;
    private String approvedBy;
    private Date approvalTimestamp;
    
    public IncidentWorkflowState() {
        super(new HashMap<>());
        this.similarIncidents = new ArrayList<>();
        this.relevantRunbooks = new ArrayList<>();
        this.fixCommands = new ArrayList<>();
        this.safetyViolations = new ArrayList<>();
        this.executionLog = new ArrayList<>();
        this.alertMetadata = new HashMap<>();
        this.diagnosticMetrics = new HashMap<>();
    }
    
    // Builder pattern for convenience
    public static IncidentWorkflowState fromAlert(com.agenticsre.swarm.model.Alert alert) {
        IncidentWorkflowState state = new IncidentWorkflowState();
        state.setAlertId(alert.getId());
        state.setAlertTitle(alert.getTitle());
        state.setAlertDescription(alert.getDescription());
        state.setErrorCode(alert.getErrorCode());
        state.setService(alert.getService());
        state.setHost(alert.getHost());
        state.setSeverity(alert.getSeverity());
        state.setAlertMetadata(alert.getMetadata() != null ? alert.getMetadata() : new HashMap<>());
        state.setCurrentAgent("router");
        state.setWorkflowStatus("in_progress");
        state.setRequiresApproval(true);
        state.addExecutionLog("Workflow started for alert: " + alert.getId());
        return state;
    }
    
    public void addExecutionLog(String logEntry) {
        this.executionLog.add(logEntry);
    }
    
    // Getters and Setters
    public String getAlertId() { return alertId; }
    public void setAlertId(String alertId) { this.alertId = alertId; }
    
    public String getAlertTitle() { return alertTitle; }
    public void setAlertTitle(String alertTitle) { this.alertTitle = alertTitle; }
    
    public String getAlertDescription() { return alertDescription; }
    public void setAlertDescription(String alertDescription) { this.alertDescription = alertDescription; }
    
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    
    public String getService() { return service; }
    public void setService(String service) { this.service = service; }
    
    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }
    
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    
    public Map<String, Object> getAlertMetadata() { return alertMetadata; }
    public void setAlertMetadata(Map<String, Object> alertMetadata) { this.alertMetadata = alertMetadata; }
    
    public String getProblemCategory() { return problemCategory; }
    public void setProblemCategory(String problemCategory) { this.problemCategory = problemCategory; }
    
    public String getProblemSubcategory() { return problemSubcategory; }
    public void setProblemSubcategory(String problemSubcategory) { this.problemSubcategory = problemSubcategory; }
    
    public String getRouterReasoning() { return routerReasoning; }
    public void setRouterReasoning(String routerReasoning) { this.routerReasoning = routerReasoning; }
    
    public List<HistoricalIncident> getSimilarIncidents() { return similarIncidents; }
    public void setSimilarIncidents(List<HistoricalIncident> similarIncidents) { this.similarIncidents = similarIncidents; }
    
    public String getInvestigatorSummary() { return investigatorSummary; }
    public void setInvestigatorSummary(String investigatorSummary) { this.investigatorSummary = investigatorSummary; }
    
    public List<String> getRelevantRunbooks() { return relevantRunbooks; }
    public void setRelevantRunbooks(List<String> relevantRunbooks) { this.relevantRunbooks = relevantRunbooks; }
    
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    
    public String getRootCause() { return rootCause; }
    public void setRootCause(String rootCause) { this.rootCause = rootCause; }
    
    public String getDiagnosticReasoning() { return diagnosticReasoning; }
    public void setDiagnosticReasoning(String diagnosticReasoning) { this.diagnosticReasoning = diagnosticReasoning; }
    
    public Map<String, Object> getDiagnosticMetrics() { return diagnosticMetrics; }
    public void setDiagnosticMetrics(Map<String, Object> diagnosticMetrics) { this.diagnosticMetrics = diagnosticMetrics; }
    
    public String getProposedFix() { return proposedFix; }
    public void setProposedFix(String proposedFix) { this.proposedFix = proposedFix; }
    
    public List<String> getFixCommands() { return fixCommands; }
    public void setFixCommands(List<String> fixCommands) { this.fixCommands = fixCommands; }
    
    public String getRemediationReasoning() { return remediationReasoning; }
    public void setRemediationReasoning(String remediationReasoning) { this.remediationReasoning = remediationReasoning; }
    
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    
    public boolean isGuardrailsPassed() { return guardrailsPassed; }
    public void setGuardrailsPassed(boolean guardrailsPassed) { this.guardrailsPassed = guardrailsPassed; }
    
    public List<String> getSafetyViolations() { return safetyViolations; }
    public void setSafetyViolations(List<String> safetyViolations) { this.safetyViolations = safetyViolations; }
    
    public String getGuardrailsReasoning() { return guardrailsReasoning; }
    public void setGuardrailsReasoning(String guardrailsReasoning) { this.guardrailsReasoning = guardrailsReasoning; }
    
    public String getCurrentAgent() { return currentAgent; }
    public void setCurrentAgent(String currentAgent) { this.currentAgent = currentAgent; }
    
    public String getWorkflowStatus() { return workflowStatus; }
    public void setWorkflowStatus(String workflowStatus) { this.workflowStatus = workflowStatus; }
    
    public List<String> getExecutionLog() { return executionLog; }
    public void setExecutionLog(List<String> executionLog) { this.executionLog = executionLog; }
    
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    
    public boolean isRequiresApproval() { return requiresApproval; }
    public void setRequiresApproval(boolean requiresApproval) { this.requiresApproval = requiresApproval; }
    
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
    
    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    
    public Date getApprovalTimestamp() { return approvalTimestamp; }
    public void setApprovalTimestamp(Date approvalTimestamp) { this.approvalTimestamp = approvalTimestamp; }
    
    // Nested class for historical incidents
    public static class HistoricalIncident {
        private String incidentId;
        private String title;
        private String description;
        private String resolution;
        private double similarityScore;
        private Date incidentDate;
        
        public HistoricalIncident() {}
        
        public HistoricalIncident(String incidentId, String title, String description, 
                                   String resolution, double similarityScore) {
            this.incidentId = incidentId;
            this.title = title;
            this.description = description;
            this.resolution = resolution;
            this.similarityScore = similarityScore;
        }
        
        // Getters and Setters
        public String getIncidentId() { return incidentId; }
        public void setIncidentId(String incidentId) { this.incidentId = incidentId; }
        
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        
        public String getResolution() { return resolution; }
        public void setResolution(String resolution) { this.resolution = resolution; }
        
        public double getSimilarityScore() { return similarityScore; }
        public void setSimilarityScore(double similarityScore) { this.similarityScore = similarityScore; }
        
        public Date getIncidentDate() { return incidentDate; }
        public void setIncidentDate(Date incidentDate) { this.incidentDate = incidentDate; }
    }
}
