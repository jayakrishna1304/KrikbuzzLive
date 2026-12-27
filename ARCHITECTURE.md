# Krikbuzz Live – System Architecture

> **A real-time cricket match centre with AI-powered commentary, predictions, fan chat and live match intelligence.**

- **Live Application:** https://krikbuzzlive-ai.netlify.app/
- **GitHub Repository:** https://github.com/jayakrishna1304/KrikbuzzLive

---

# 1. Project Overview

Krikbuzz Live is a full-stack, real-time cricket match centre developed to provide cricket fans with an interactive live match experience.

The application provides:

- Live cricket scoreboard and ball-by-ball updates.
- Real-time communication using native WebSockets.
- Automatic ball simulation for a continuously running demo match.
- Over-based fan predictions and scoring.
- Live leaderboard.
- Real-time fan chat with AI moderation.
- AI-powered ball-by-ball commentary.
- AI-powered Ask the Match.
- AI-generated match summaries.
- JWT authentication and role-based authorization.

The application follows a monolithic backend architecture using Java Spring Boot and a separate React.js frontend.

# 2. Technology Stack

| Layer | Technology |
|---|---|
| Frontend | React.js, TypeScript |
| Frontend Build Tool | Vite |
| Backend | Java, Spring Boot |
| Security | Spring Security, JWT |
| Relational Database | MySQL |
| AI-related Data Storage | MongoDB Atlas |
| Real-Time Communication | Native WebSockets |
| AI Commentary | Google Gemini |
| AI Q&A | Groq |
| AI Moderation | Groq |
| Backend Build Tool | Maven |
| Frontend Deployment | Netlify |
| Backend Deployment | Railway |
| Version Control | Git, GitHub |

# 3. High-Level System Architecture

```mermaid
flowchart TD
    USER[Cricket Fans]

    FE[React.js + TypeScript Frontend]

    API[Spring Boot Backend]
    WS[Native WebSocket Hub]

    AUTH[Spring Security + JWT]

    SIM[Ball Simulator]
    MATCH[Match Management]
    PRED[Prediction Engine]
    CHAT[Fan Chat]
    ASK[Ask the Match]
    SUMMARY[AI Match Summary]

    MYSQL[(MySQL Database)]
    MONGO[(MongoDB Atlas)]

    GEMINI[Google Gemini]
    GROQ[Groq AI]

    USER --> FE

    FE --> API
    FE <--> WS

    API --> AUTH
    API --> MATCH
    API --> PRED
    API --> CHAT
    API --> ASK
    API --> SUMMARY

    SIM --> MATCH
    SIM --> MYSQL
    SIM --> WS

    MATCH --> MYSQL
    PRED --> MYSQL
    CHAT --> MYSQL
    ASK --> MYSQL

    CHAT --> GROQ
    ASK --> GROQ
    SIM --> GEMINI

    API --> MONGO
```

## Architecture Explanation

The application consists of the following major components:

**1. React.js Frontend**

Responsible for rendering the user interface, managing application state, calling REST APIs and establishing WebSocket connections.

**2. Spring Boot Backend**

Handles application business logic, authentication, match management, predictions, chat, AI integration and real-time communication.

**3. REST API Layer**

Processes HTTP requests from the frontend and returns application data.

**4. WebSocket Hub**

Maintains persistent connections with connected fans and broadcasts live match events.

**5. Ball Simulator**

Continuously generates deliveries for the demo match and drives the live match experience.

**6. MySQL**

Stores structured relational application data.

**7. MongoDB Atlas**

Provides storage for AI-related application data.

**8. AI Services**

Gemini handles ball commentary, while Groq supports Ask the Match and chat moderation.

# 4. Frontend Architecture

The frontend is developed using React.js and TypeScript.

### Responsibilities

- User registration and login.
- Displaying live match information.
- Rendering the scoreboard and ball-by-ball feed.
- Establishing and maintaining WebSocket connections.
- Recovering missed match updates.
- Submitting fan predictions.
- Displaying prediction results and leaderboard information.
- Supporting real-time fan chat.
- Providing AI-powered match interactions.
- Managing loading, error and connection states.

### Frontend Communication

The frontend communicates with the backend through two primary channels:

**REST APIs**

Used for authentication, match information, predictions, leaderboard, chat and AI requests.

**WebSockets**

Used for receiving live match events without repeatedly polling the backend.

# 5. Backend Architecture

The backend is developed using Java and Spring Boot using a monolithic architecture.

### Main Responsibilities

- Authentication and authorization.
- User and role management.
- Match and innings management.
- Ball simulation.
- Score calculation.
- Delivery persistence.
- WebSocket communication.
- Prediction creation and evaluation.
- Leaderboard generation.
- Fan chat and rate limiting.
- AI commentary and match assistance.
- AI chat moderation.

### Security Architecture

Spring Security and JWT are used for authentication and authorization.

The general authentication flow:

1. A user registers or logs in.
2. The backend validates the credentials.
3. Passwords are handled using password hashing.
4. A JWT token is generated after successful authentication.
5. The frontend uses the token for protected API requests.
6. The backend validates the token and enforces authorization rules.

User roles are enforced on the server rather than relying on frontend restrictions.

# 6. Ball Simulator and Live Match Processing

The application includes a continuously running ball simulator for the demo match.

**Demo Match ID:** `demo`

**Simulation interval:** 3 seconds.

### Ball Processing Flow

1. The simulator generates a delivery.
2. The backend processes the delivery.
3. Runs, wickets, extras and legal-ball counts are updated.
4. The delivery receives an increasing sequence number.
5. Delivery information is persisted.
6. The updated match event is published through the WebSocket hub.
7. Connected clients receive the live update.

The simulator supports innings progression and match completion.

### Scoreboard Calculations

The backend is responsible for maintaining the match score.

Important scoreboard information includes:

- Total runs.
- Wickets.
- Overs.
- Legal deliveries.
- Run rate.
- Innings status.
- Match result.

Only legal deliveries contribute to the over count.

The backend remains the source of truth for match scoring.

# 7. WebSocket Architecture and Reconnection

Native WebSockets are used for real-time match communication.

The objective is to deliver every ball to connected fans and allow clients to recover missed deliveries after temporary network interruptions.

### WebSocket Connection

Example:

```text
/ws?matchId=demo&since=105
```

Where:

- `matchId` identifies the match.
- `since` represents the last sequence number received by the client.

### Sequence Number Management

Each delivery receives an increasing sequence number.

For example:

```text
101
102
103
104
105
106
107
```

The frontend tracks the last successfully processed sequence number.

### Reconnection Flow

```mermaid
sequenceDiagram
    participant F as Frontend
    participant W as WebSocket Hub
    participant D as MySQL
    participant S as Simulator

    F->>W: Connect with matchId and since=105
    W->>D: Retrieve deliveries after sequence 105
    D-->>W: Return missed deliveries
    W-->>F: Replay deliveries in order
    S->>D: Store next delivery
    S->>W: Publish new ball event
    W-->>F: Deliver live update
```

### Recovery Process

1. The frontend remembers the last received sequence number.
2. A temporary network interruption occurs.
3. The client attempts to reconnect.
4. The client provides the match ID and last received sequence number.
5. The backend retrieves subsequent deliveries.
6. Missed deliveries are replayed in order.
7. The client resumes receiving live updates.

This design helps prevent fans from missing deliveries during temporary network interruptions.

# 8. Database Architecture and Data Model

The application uses MySQL for structured relational application data and MongoDB for AI-related data.

## 8.1 MySQL Data Model

The main conceptual entities include:

| Entity | Responsibility |
|---|---|
| User | Stores user and authentication-related information |
| Match | Stores match information and status |
| Player | Stores player information |
| Match Player | Associates players with matches |
| Match Innings | Stores innings information |
| Ball | Stores individual delivery information |
| Prediction | Stores fan predictions |
| Prediction Result | Represents evaluated prediction results, where applicable |
| Chat | Stores match-based fan messages |

The exact physical table names and columns are defined by the database schema.

## 8.2 Conceptual Entity Relationships

```mermaid
erDiagram
    USER ||--o{ PREDICTION : creates
    USER ||--o{ CHAT : sends

    MATCH ||--o{ MATCH_INNINGS : contains
    MATCH ||--o{ MATCH_PLAYER : includes
    MATCH ||--o{ CHAT : has

    MATCH_INNINGS ||--o{ BALL : contains
    MATCH_INNINGS ||--o{ PREDICTION : receives

    PLAYER ||--o{ MATCH_PLAYER : participates
    MATCH ||--o{ PREDICTION : receives
```

### Relationship Explanation

- A match contains multiple innings.
- An innings contains multiple ball deliveries.
- A match includes multiple players.
- Users can create multiple predictions.
- Predictions are associated with match and innings information.
- Users can send multiple chat messages.
- Chat messages belong to a match.

The diagram describes the conceptual relationships. Actual foreign keys and cardinalities should be verified against the MySQL schema.

## 8.3 MySQL vs MongoDB

**MySQL**

Used for structured application data such as users, matches, innings, balls, predictions and chat.

**MongoDB**

Used for AI-related application data where a flexible document-based structure is useful.

This separation allows the core cricket application to maintain relational data while supporting AI-related storage requirements.

# 9. Prediction Engine and Leaderboard

Krikbuzz Live provides over-based fan predictions.

Fans predict the total runs scored in the upcoming over.

### Prediction Buckets

- `0-5`
- `6-10`
- `11+`

### Prediction Lifecycle

```mermaid
flowchart TD
    A[Upcoming Over Available]
    B[Fan Submits Prediction]
    C[Backend Validates Prediction]
    D[Prediction Stored]
    E[Over Starts]
    F[Prediction Locked]
    G[Over Completes]
    H[Backend Evaluates Prediction]
    I[Points Awarded]
    J[Leaderboard Updated]

    A --> B
    B --> C
    C --> D
    D --> E
    E --> F
    F --> G
    G --> H
    H --> I
    I --> J
```

### Scoring Rules

| Prediction Result | Points |
|---|---:|
| Correct bucket | 10 |
| Adjacent bucket | 3 |

The backend is the source of truth for prediction validation and points calculation.

The frontend displays prediction status and results.

# 10. Fan Chat and AI Moderation

The fan chat module provides match-based communication.

### Chat Features

- Match-specific chat.
- Persistent messages.
- Real-time communication.
- Message rate limiting.
- AI-powered moderation.

### Rate Limiting

The application enforces a limit of five messages per ten seconds.

### AI Moderation Flow

```mermaid
flowchart TD
    A[Fan Sends Message]
    B[Backend Receives Message]
    C[Rate Limit Validation]
    D[Groq AI Moderation]
    E{Message Allowed?}
    F[Persist and Process Message]
    G[Reject Message]
    H[HTTP 422 Response]

    A --> B
    B --> C
    C --> D
    D --> E
    E -->|Yes| F
    E -->|No| G
    G --> H
```

Groq AI evaluates chat messages for abusive or inappropriate content.

Messages rejected by moderation return HTTP 422.

# 11. AI Integration Architecture

The application integrates Google Gemini and Groq for different AI capabilities.

## 11.1 Gemini AI – Ball-by-Ball Commentary

Gemini generates contextual commentary using ball information.

Responsibilities:

- Generate commentary for deliveries.
- Use match ball information as the basis for commentary.
- Keep AI processing separate from the live scoring flow.

The live scoring process should not depend on AI response time.

## 11.2 Groq AI – Ask the Match

Ask the Match allows fans to ask questions about the ongoing match.

Examples:

- Who is the top scorer?
- What is the current score?
- How many wickets have fallen?

The application uses available match information to support answers.

The goal is to avoid inventing statistics that cannot be supported by stored match data.

## 11.3 Groq AI – Chat Moderation

Groq is used to evaluate submitted fan messages.

The moderation process helps identify abusive or inappropriate content before messages are accepted.

## 11.4 AI Match Summary

The application provides an AI-powered match summary when requested by a user.

It offers a conversational overview of available match information.

# 12. API and WebSocket Contract

The application exposes backend REST APIs for authentication, match information, predictions, leaderboard, chat and AI functionality.

The following endpoints are part of the required evaluation contract and should be checked against the actual Spring Boot controller mappings.

| Method | Required Endpoint | Purpose |
|---|---|---|
| GET | `/api/health` | Health check |
| POST | `/api/auth/signup` | User registration |
| POST | `/api/auth/login` | User login |
| GET | `/api/matches` | Retrieve matches |
| GET | `/api/matches/{id}/balls?since={seq}` | Retrieve deliveries after a sequence |
| WS | `/ws?matchId={id}&since={seq}` | Live updates and recovery |
| POST | `/api/matches/{id}/predictions` | Submit prediction |
| GET | `/api/matches/{id}/leaderboard` | Retrieve leaderboard |
| POST | `/api/matches/{id}/chat` | Submit chat message |
| POST | `/api/matches/{id}/ask` | Ask match-related questions |
| POST | `/api/matches/{id}/simulate` | Admin-only simulation |

### Important Contract Details

- Authentication responses should provide a JWT token and user information.
- Bearer token authentication should be used for protected endpoints.
- Ball retrieval should support sequence-based recovery.
- WebSocket messages should identify ball events using the required message type and sequence number.
- Prediction requests should support innings, over and bucket.
- Prediction buckets must be `0-5`, `6-10` or `11+`.
- Chat moderation should reject disallowed messages with HTTP 422.
- Simulation access must be restricted to administrators.

**Note:** This table documents the required external contract. Verify the actual controller paths, request DTOs and response fields before claiming exact contract compliance.

# 13. Architecture Trade-offs and Design Decisions

## 13.1 MySQL Instead of Using Only MongoDB

MySQL was selected for core application data because matches, innings, deliveries, users and predictions have structured relationships.

Relational storage provides constraints and transactional operations useful for maintaining consistent application data.

MongoDB is used separately for AI-related application data.

**Trade-off:** Relational schemas require more deliberate table and relationship design, while document databases offer more flexible structures.

## 13.2 Native WebSockets Instead of Polling

WebSockets maintain a persistent, bidirectional connection between the frontend and backend.

This avoids continuously requesting unchanged match data through repeated HTTP polling.

Sequence-based recovery supports reconnecting clients.

**Trade-off:** WebSocket connections require connection lifecycle management, recovery logic and additional server resources.

## 13.3 Monolithic Backend Instead of Microservices

A Spring Boot monolithic architecture was selected to keep development, deployment and maintenance manageable for the current project scope.

Application modules share the same backend deployment.

**Trade-off:** The monolith is simpler to operate initially, but scaling individual modules independently is more difficult than with separate services.

## 13.4 Backend-Driven Prediction Scoring

Prediction scoring is handled by the backend rather than the frontend.

This prevents clients from controlling their own points and keeps prediction evaluation consistent.

**Trade-off:** The frontend depends on backend responses to display authoritative prediction results.

## 13.5 Asynchronous AI Processing

AI commentary is separated from the live scoring process.

This prevents slow AI responses from becoming a dependency for core scoreboard updates.

**Trade-off:** AI output may arrive after the corresponding live delivery has already been displayed.

# 14. Deployment Architecture

The application is deployed using separate hosting services.

| Component | Platform |
|---|---|
| React.js Frontend | Netlify |
| Spring Boot Backend | Railway |
| MySQL Database | Railway MySQL |
| MongoDB | MongoDB Atlas |
| AI Services | Google Gemini and Groq |

### Production Frontend

https://krikbuzzlive-ai.netlify.app/

### GitHub Repository

https://github.com/jayakrishna1304/KrikbuzzLive

The production frontend communicates with the backend through HTTPS REST APIs and secure WebSocket connections.

Environment variables are used to configure production database connections, security credentials and AI API keys.

Secrets should never be committed to the public repository.

# 15. Scalability and Limitations

The current application uses a monolithic backend and native WebSocket communication.

Potential bottlenecks as the number of connected fans grows include:

- WebSocket connection capacity.
- Message broadcasting workload.
- Database read and write throughput.
- Concurrent prediction requests.
- AI service rate limits and response times.

### Future Scaling Approach

Potential improvements include:

1. Multiple backend instances behind a load balancer.
2. Redis Pub/Sub for cross-instance WebSocket event broadcasting.
3. Database indexing and query optimization.
4. Caching frequently requested match information.
5. Asynchronous AI processing.
6. Monitoring and connection management.

Redis-based multi-instance broadcasting is a future enhancement and is not part of the current implementation.

# 16. Future Enhancements

- Redis Pub/Sub for distributed WebSocket communication.
- Automatic AI innings summaries with three highlights.
- Push notifications for wickets.
- Progressive Web App support.
- Offline scorecard access.
- Advanced match analytics.
- Improved scalability for larger concurrent audiences.

---

# 17. Conclusion

Krikbuzz Live demonstrates the development of a full-stack real-time sports application using Java Spring Boot, React.js, relational and document databases, native WebSockets and AI integrations.

The project brings together live match simulation, real-time communication, prediction systems, fan engagement, authentication and AI-powered match intelligence in one application.

**Krikbuzz Live – Every Ball. Every Prediction. Every Moment.**
