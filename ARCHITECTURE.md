# Krikbuzz Live – System Architecture

## 1. Project Overview

Krikbuzz Live is a real-time cricket match centre built using Java Spring Boot and React.js.

The platform provides live ball-by-ball updates, AI-powered commentary, fan predictions, leaderboards, real-time chat and match intelligence.

The application uses a continuously running demo match with the match ID `demo`.

## 2. Technology Stack

| Component | Technology |
|---|---|
| Frontend | React.js, TypeScript |
| Backend | Java, Spring Boot |
| Authentication | Spring Security, JWT |
| Relational Database | MySQL |
| AI Data Storage | MongoDB Atlas |
| Real-Time Communication | Native WebSockets |
| AI Commentary | Google Gemini |
| AI Q&A | Groq |
| AI Moderation | Groq |
| Frontend Deployment | Netlify |
| Backend Deployment | Railway |

## 3. High-Level Architecture

```mermaid
flowchart TD
    U[Users / Cricket Fans]
    FE[React.js Frontend]
    API[Spring Boot REST APIs]
    WS[Native WebSocket Hub]
    AUTH[Spring Security + JWT]
    DB[(MySQL)]
    MDB[(MongoDB Atlas)]
    SIM[Ball Simulator]
    PRED[Prediction Engine]
    CHAT[Fan Chat]
    MOD[Groq AI Moderation]
    ASK[Ask the Match - Groq]
    GEM[Gemini AI Commentary]
    SUMMARY[AI Match Summary]

    U --> FE
    FE --> API
    FE <--> WS
    API --> AUTH
    API --> DB
    API --> MDB
    SIM --> DB
    SIM --> WS
    API --> PRED
    API --> CHAT
    CHAT --> MOD
    API --> ASK
    ASK --> DB
    ASK --> MDB
    SIM --> GEM
    API --> SUMMARY
```

## 4. Frontend Architecture

The frontend is developed using React.js and TypeScript.

Responsibilities:

- Display live match information.
- Connect to backend REST APIs.
- Establish WebSocket connections.
- Display ball-by-ball updates.
- Manage prediction interactions.
- Display leaderboard information.
- Support fan chat.
- Provide AI-powered match interactions.
- Handle loading, error and connection states.

## 5. Backend Architecture

The backend is developed using Java and Spring Boot.

The backend handles:

- Authentication and authorization.
- Match and innings management.
- Ball simulation and score calculations.
- Prediction management and scoring.
- Leaderboard generation.
- Fan chat and rate limiting.
- AI integrations.
- WebSocket communication.

Spring Security and JWT are used to protect authenticated endpoints and enforce user roles.

## 6. Ball Simulator and Live Match Flow

The ball simulator continuously generates deliveries for the demo match.

The simulator:

1. Generates the next delivery.
2. Processes runs, wickets and extras.
3. Updates innings and scoreboard information.
4. Assigns an increasing sequence number to each delivery.
5. Persists match delivery data.
6. Publishes live match updates through WebSockets.

The simulator operates independently of individual frontend sessions.

## 7. WebSocket Architecture and Recovery

Native WebSockets are used to broadcast match updates to connected clients.

Each delivery is assigned a sequence number.

Example connection:

```text
/ws?matchId=demo&since=105
```

Reconnection process:

1. The frontend tracks the last received sequence number.
2. When the connection is interrupted, it attempts to reconnect.
3. The client sends the match ID and last received sequence number.
4. The backend retrieves deliveries after that sequence.
5. Missed deliveries are replayed in order.
6. Live updates continue through the WebSocket connection.

This mechanism helps users recover missed deliveries after temporary network interruptions.

## 8. Prediction and Leaderboard Architecture

Fans predict the runs scored in the upcoming over.

Available prediction buckets:

- 0-5
- 6-10
- 11+

Prediction lifecycle:

1. The backend exposes the upcoming prediction window.
2. The fan selects a prediction bucket.
3. The backend validates the prediction.
4. Predictions become locked when the over starts.
5. After the over finishes, the backend evaluates predictions.
6. Points are awarded according to prediction accuracy.
7. Leaderboard information reflects the scored predictions.

Scoring:

- Correct bucket: 10 points.
- Adjacent bucket: 3 points.

The backend is the source of truth for prediction scoring.

## 9. Fan Chat and AI Moderation

The chat module supports match-based fan communication.

Features:

- Message submission and retrieval.
- Persistent chat messages.
- Rate limiting of five messages per ten seconds.
- Groq-powered AI moderation.

The moderation service checks submitted messages for abusive or inappropriate content. Messages rejected by moderation return HTTP 422.

## 10. AI Integration

### Gemini AI – Commentary

Gemini generates contextual commentary based on ball information.

### Groq AI – Ask the Match

Groq powers the match question-and-answer functionality using available match information.

The system is designed to avoid unsupported match statistics.

### Groq AI – Chat Moderation

Groq evaluates chat messages and helps block abusive or inappropriate content.

### AI Match Summary

The application can generate an AI-powered match summary when requested.

## 11. Database Architecture

### MySQL

Stores relational application data, including:

- Users.
- Matches and players.
- Match innings.
- Ball-by-ball deliveries.
- Predictions and results.
- Leaderboard-related data.
- Chat messages.

### MongoDB Atlas

Used for AI-related application data.

## 12. Deployment Architecture

The application is deployed using separate frontend and backend services.

| Component | Platform |
|---|---|
| React.js Frontend | Netlify |
| Spring Boot Backend | Railway |
| MySQL | Railway MySQL |
| MongoDB | MongoDB Atlas |
| AI Services | Gemini and Groq |

Production frontend:

https://krikbuzzlive-ai.netlify.app/

GitHub repository:

https://github.com/jayakrishna1304/KrikbuzzLive

## 13. Future Improvements

- Redis Pub/Sub for multi-instance WebSocket scaling.
- Automatic AI innings summaries with three highlights.
- Wicket notifications.
- Progressive Web App support.
- Improved scalability for larger concurrent audiences.

---

**Krikbuzz Live – Every Ball. Every Prediction. Every Moment.**
