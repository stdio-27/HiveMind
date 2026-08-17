package com.agenticsre.swarm.workflow;

import com.agenticsre.swarm.agent.InvestigatorAgent;
import com.agenticsre.swarm.agent.RouterAgent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * LangGraph4j workflow orchestration for incident response
 * Coordinates multiple AI agents through shared state
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class IncidentWorkflow {

    private final RouterAgent routerAgent;
    private final InvestigatorAgent investigatorAgent;

    /**
     * Router Agent node function for LangGraph4j
     * Classifies the incident and routes to appropriate next agent
     */
    public IncidentWorkflowState routerNode(IncidentWorkflowState state) {
        log.info("Executing Router Agent node for alert: {}", state.getAlertId());
        
        try {
            // Execute Router Agent classification
            IncidentWorkflowState updatedState = routerAgent.classify(state);
            
            // Update workflow status
            updatedState.setWorkflowStatus("routed");
            updatedState.addExecutionLog("Workflow: Router node completed successfully");
            
            log.info("Router Agent node completed for alert: {} - Next agent: {}", 
                    state.getAlertId(), updatedState.getCurrentAgent());
            
            return updatedState;
            
        } catch (Exception e) {
            log.error("Router Agent node failed for alert: {}", state.getAlertId(), e);
            state.setWorkflowStatus("failed");
            state.setErrorMessage("Router node failed: " + e.getMessage());
            state.addExecutionLog("Workflow: Router node failed - " + e.getMessage());
            return state;
        }
    }

    /**
     * Conditional routing function based on problem category
     * Determines which agent should handle the incident next
     */
    public String routeByCategory(IncidentWorkflowState state) {
        String category = state.getProblemCategory();
        log.info("Routing decision for alert: {} - Category: {}", state.getAlertId(), category);
        
        // Route based on problem category
        // For now, all routes go to investigator, but this can be expanded
        switch (category) {
            case "database":
            case "network":
            case "application":
            case "infrastructure":
            case "security":
            case "external":
                return "investigator";
            case "unknown":
            default:
                // Unknown categories still go to investigator for manual review
                return "investigator";
        }
    }

    /**
     * Investigator Agent node function
     * Implements RAG-based historical incident search
     */
    public IncidentWorkflowState investigatorNode(IncidentWorkflowState state) {
        log.info("Executing Investigator Agent node for alert: {}", state.getAlertId());
        
        try {
            // Execute Investigator Agent RAG search
            IncidentWorkflowState updatedState = investigatorAgent.investigate(state);
            
            // Update workflow status
            updatedState.setWorkflowStatus("investigated");
            updatedState.setCurrentAgent("diagnostic");
            updatedState.addExecutionLog("Workflow: Investigator node completed successfully");
            
            log.info("Investigator Agent node completed for alert: {} - Found {} similar incidents", 
                    state.getAlertId(), 
                    updatedState.getSimilarIncidents() != null ? updatedState.getSimilarIncidents().size() : 0);
            
            return updatedState;
            
        } catch (Exception e) {
            log.error("Investigator Agent node failed for alert: {}", state.getAlertId(), e);
            state.setWorkflowStatus("failed");
            state.setErrorMessage("Investigator node failed: " + e.getMessage());
            state.addExecutionLog("Workflow: Investigator node failed - " + e.getMessage());
            return state;
        }
    }

    /**
     * Diagnostic Agent node function (placeholder for future phases)
     */
    public IncidentWorkflowState diagnosticNode(IncidentWorkflowState state) {
        log.info("Executing Diagnostic Agent node for alert: {}", state.getAlertId());
        
        // Placeholder for Diagnostic Agent implementation
        state.addExecutionLog("Workflow: Diagnostic node started (not yet implemented)");
        
        return state;
    }

    /**
     * Remediation Agent node function (placeholder for future phases)
     */
    public IncidentWorkflowState remediationNode(IncidentWorkflowState state) {
        log.info("Executing Remediation Agent node for alert: {}", state.getAlertId());
        
        // Placeholder for Remediation Agent implementation
        state.addExecutionLog("Workflow: Remediation node started (not yet implemented)");
        
        return state;
    }

    /**
     * Guardrails Agent node function (placeholder for future phases)
     */
    public IncidentWorkflowState guardrailsNode(IncidentWorkflowState state) {
        log.info("Executing Guardrails Agent node for alert: {}", state.getAlertId());
        
        // Placeholder for Guardrails Agent implementation
        state.addExecutionLog("Workflow: Guardrails node started (not yet implemented)");
        
        return state;
    }
}
