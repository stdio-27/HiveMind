# Swarm (Agentic SRE)

Swarm is an AI-powered Site Reliability Engineering (SRE) incident management and response system. It uses an autonomous multi-agent architecture to automate the triage, classification, and investigation of system alerts and incidents.

## Overview

The system orchestrates multiple AI agents using **LangGraph4j** to manage complex workflows and shared state. It integrates with **Google Gemini** models via **LangChain4j** for natural language understanding and embedding generation, and utilizes **Weaviate** as a vector database to perform Retrieval-Augmented Generation (RAG) on historical incident data.

### Key Components

*   **Router Agent**: Acts as the first line of defense. It analyzes incoming system alerts and classifies them into specific problem categories (e.g., database, network, application, security, infrastructure).
*   **Investigator Agent**: Triggered after classification, this agent searches historical incident data (via RAG) to find similar past issues, providing context and preliminary findings for the current alert.
*   *(Future Phases)*: The workflow is designed to be extensible, with placeholders for **Diagnostic**, **Remediation**, and **Guardrails** agents.

## Technologies Used

*   **Java 21**
*   **Spring Boot** (WebMVC, Data JPA)
*   **LangChain4j** (Google Gemini integration)
*   **LangGraph4j** (Agent workflow orchestration)
*   **Weaviate** (Vector Database)
*   **PostgreSQL / H2** (Relational data)
*   **Maven**

## Getting Started

### Prerequisites

*   Java 21 or higher
*   Maven
*   A Google Gemini API Key

### Configuration

The application requires a Gemini API key to function. Set the `GEMINI_API_KEY` environment variable before running the application:

```bash
# On Linux/macOS
export GEMINI_API_KEY="your-gemini-api-key"

# On Windows (PowerShell)
$env:GEMINI_API_KEY="your-gemini-api-key"
```

The application is configured to use the following models by default (see `src/main/resources/application.properties`):
*   Chat Model: `gemini-3.5-flash`
*   Embedding Model: `gemini-embedding-001`

### Running the Application

You can run the application using the Maven wrapper:

```bash
./mvnw spring-boot:run
```

The server will start on `http://localhost:8080` (default port).

## Project Structure

*   `src/main/java/com/agenticsre/swarm/agent/`: Contains the AI agent implementations (`RouterAgent`, `InvestigatorAgent`).
*   `src/main/java/com/agenticsre/swarm/workflow/`: Contains the LangGraph4j workflow definitions (`IncidentWorkflow`, `IncidentWorkflowState`).
*   `src/main/java/com/agenticsre/swarm/config/`: Configuration classes for LangChain4j and Weaviate.
*   `src/main/java/com/agenticsre/swarm/controller/`: REST API endpoints for receiving alerts.
*   `src/main/java/com/agenticsre/swarm/data/`: Data loaders for historical incidents.
