# 🏏 Krikbuzz Live – Real-Time Cricket Match Centre with AI

\<p align="center">
&#x20; \<strong>Every Ball. Every Prediction. Every Moment.\</strong>
\</p>

\<p align="center">
&#x20; \<a href="[https://krikbuzzlive-ai.netlify.app/](https://krikbuzzlive-ai.netlify.app/)">🌐 Live Application\</a> |
&#x20; \<a href="[https://github.com/jayakrishna1304/KrikbuzzLive](https://github.com/jayakrishna1304/KrikbuzzLive)">📂 GitHub Repository\</a> |
&#x20; \<a href="./ARCHITECTURE.md">🏗️ System Architecture\</a>
\</p>

---

## 📌 1. About the Project

**Krikbuzz Live** is a full-stack, real-time cricket match centre inspired by modern live sports platforms. It brings cricket fans together through live scores, ball-by-ball updates, AI-powered commentary, predictions, leaderboards and interactive fan chat.

The platform features an always-live demo cricket match with the match ID `demo`. A backend ball simulator continuously generates deliveries and broadcasts updates to connected users through native WebSockets.

Fans can follow live match action, predict runs for upcoming overs, compete with other fans, interact through match-based chat and ask AI-powered questions about the match.

The application is built using **Java, Spring Boot, React.js, TypeScript, MySQL, MongoDB, Native WebSockets, Google Gemini AI and Groq AI**.

### 🌐 Live Application

**Live Website:** [https://krikbuzzlive-ai.netlify.app/](https://krikbuzzlive-ai.netlify.app/)

**GitHub Repository:** [https://github.com/jayakrishna1304/KrikbuzzLive](https://github.com/jayakrishna1304/KrikbuzzLive)

**Architecture Documentation:** [ARCHITECTURE.md](./ARCHITECTURE.md)

---

## ✨ 2. Key Features

### 🏏 Real-Time Cricket Match Centre

- Always-live demo match with match ID `demo`.
- Automatic ball simulator.
- Live scoreboard displaying runs, wickets, overs and run rate.
- Ball-by-ball delivery updates.
- Two-innings match flow.
- Match completion and winner information.
- Real-time scoreboard synchronization.

### ⚡ WebSocket-Based Real-Time Communication

- Native WebSocket implementation.
- Match-specific connections.
- Live ball updates to connected fans.
- Increasing sequence numbers for deliveries.
- Automatic reconnection support.
- Missed-ball recovery after network disconnection.
- Ordered delivery replay before continuing live updates.

### 🎯 Fan Predictions

Fans predict the total runs scored in the upcoming over.

**Prediction Buckets:**

- `0-5`
- `6-10`
- `11+`

**Prediction Rules:**

- One prediction per fan per prediction window.
- Predictions lock when the over starts.
- Predictions are evaluated after the over finishes.
- Prediction scoring is handled by the backend.

**Points System:**

| Prediction Result   | Points |
| ------------------- | -----: |
| Correct prediction  |     10 |
| Adjacent prediction |      3 |

### 🏆 Live Leaderboard

- Displays fan rankings based on prediction performance.
- Backend-driven points calculation.
- Updates as predictions are evaluated.
- Tracks user prediction performance.

### 💬 Real-Time Fan Chat

- Match-based fan communication.
- Persistent chat messages.
- Real-time chat experience.
- Rate limiting of 5 messages per 10 seconds.
- AI-powered chat moderation.
- Rejection of messages identified as abusive or inappropriate.

### 🤖 AI-Powered Features

**Google Gemini – Ball-by-Ball Commentary**

- Generates AI commentary for deliveries.
- Uses ball information as the basis for commentary.
- Commentary processing is separated from the core live scoring flow.

**Groq – Ask the Match**

- Allows fans to ask questions about the ongoing match.
- Provides match-related information and insights.
- Uses available match information to support answers.
- Designed to avoid unsupported match statistics.

**Groq – AI Chat Moderation**

- Evaluates submitted fan messages.
- Identifies abusive or inappropriate content.
- Blocks messages rejected by moderation.
- Returns HTTP 422 for messages rejected by moderation.

**AI Match Summary**

- Generates an AI-powered match summary when requested.
- Provides a conversational overview of available match information.

### 🔐 Authentication and Authorization

- User registration and login.
- Spring Security integration.
- JWT-based authentication.
- Password hashing.
- Role-based authorization.
- Protected backend endpoints.

### 📱 Responsive User Interface

- Developed using React.js and TypeScript.
- Mobile-responsive interface.
- Interactive match centre.
- Loading and error handling.
- Prediction status indicators and animations.
- Real-time frontend updates.

---

## 📊 3. Implementation Status

| Feature                               | Implementation Status |
| ------------------------------------- | --------------------- |
| User registration and login           | Implemented           |
| JWT authentication and authorization  | Implemented           |
| Live match simulator                  | Implemented           |
| Ball-by-ball feed                     | Implemented           |
| Scoreboard and innings management     | Implemented           |
| Native WebSocket communication        | Implemented           |
| Reconnection and missed-ball recovery | Implemented           |
| Fan predictions                       | Implemented           |
| Backend prediction scoring            | Implemented           |
| Leaderboard                           | Implemented           |
| Fan chat                              | Implemented           |
| Chat rate limiting                    | Implemented           |
| Groq AI chat moderation               | Implemented           |
| Gemini AI commentary                  | Implemented           |
| Groq Ask the Match                    | Implemented           |
| AI match summary on request           | Implemented           |
| Responsive frontend                   | Implemented           |

---

## 🛠️ 4. Technology Stack

| Category                | Technologies         |
| ----------------------- | -------------------- |
| Frontend                | React.js, TypeScript |
| Frontend Build Tool     | Vite                 |
| Backend                 | Java, Spring Boot    |
| Security                | Spring Security, JWT |
| Relational Database     | MySQL                |
| AI-Related Data Storage | MongoDB Atlas        |
| Real-Time Communication | Native WebSockets    |
| AI Commentary           | Google Gemini        |
| AI Q&A                  | Groq                 |
| AI Moderation           | Groq                 |
| Backend Build Tool      | Maven                |
| Deployment              | Railway, Netlify     |
| Version Control         | Git, GitHub          |

---

## 🏗️ 5. System Architecture

```mermaid
flowchart TD
    A[Cricket Fans] --> B[React.js + TypeScript Frontend]

    B --> C[Spring Boot REST APIs]
    B <--> D[Native WebSocket Hub]

    C --> E[Spring Security + JWT]
    C --> F[(MySQL Database)]
    C --> G[(MongoDB Atlas)]

    H[Ball Simulator] --> F
    H --> D

    C --> I[Prediction Engine]
    C --> J[Fan Chat]

    J --> K[Groq AI Moderation]

    C --> L[Ask the Match]
    L --> M[Groq AI]

    H --> N[Gemini AI Commentary]

    C --> O[AI Match Summary]
```

### Architecture Overview

- **React.js:** Frontend user interface.
- **Spring Boot:** Backend business logic and application services.
- **REST APIs:** Frontend-to-backend communication.
- **Native WebSockets:** Real-time match event delivery.
- **Ball Simulator:** Generates demo match deliveries.
- **MySQL:** Stores structured relational application data.
- **MongoDB Atlas:** Stores AI-related application data.
- **Gemini:** AI-powered ball commentary.
- **Groq:** Ask the Match and AI chat moderation.

For detailed architecture, database relationships, WebSocket recovery and design trade-offs, see [ARCHITECTURE.md](./ARCHITECTURE.md).

---

## 🔄 6. WebSocket Reconnection and Recovery

Every delivery is assigned an increasing sequence number.

Example WebSocket connection:

```text
/ws?matchId=demo&since=105
```

### Reconnection Flow

1. The frontend remembers the last successfully received sequence number.
2. When the network disconnects, the client attempts to reconnect.
3. The client sends the match ID and last received sequence number.
4. The backend retrieves missed deliveries.
5. Missed deliveries are replayed in sequence order.
6. The client continues receiving live updates.

This helps fans recover match events after temporary network interruptions.

---

## 🗄️ 7. Database Design

### MySQL

Used for structured relational application data, including:

- Users and authentication-related information.
- Matches and players.
- Match innings.
- Ball-by-ball deliveries.
- Predictions and prediction results.
- Leaderboard-related information.
- Fan chat data.

### MongoDB Atlas

Used for AI-related application data.

The database architecture and conceptual entity relationships are documented in [ARCHITECTURE.md](./ARCHITECTURE.md).

---

## 📂 8. Project Structure

```text
KrikbuzzLive/
│
├── backend/
│   └── KrikbuzzLive-Backend/
│       ├── src/
│       ├── pom.xml
│       └── mvnw
│
├── frontend/
│   ├── src/
│   ├── public/
│   ├── package.json
│   ├── vite.config.ts
│   └── .env.example
│
├── ARCHITECTURE.md
└── README.md
```

---

## ⚙️ 9. Local Installation and Setup

### Prerequisites

**Backend**

- Java JDK (version compatible with the project).
- Maven.
- MySQL.
- MongoDB connection.

**Frontend Development**

- npm.
- React.js and TypeScript dependencies installed through the project.

**AI Services**

- Google Gemini API key.
- Groq API key.

**Development Tools**

- IntelliJ IDEA or Eclipse.
- Visual Studio Code.
- Git and GitHub.

### Step 1: Clone the Repository

```bash
git clone https://github.com/jayakrishna1304/KrikbuzzLive.git

cd KrikbuzzLive
```

### Step 2: Backend Setup – Spring Boot

Navigate to the backend directory:

```bash
cd backend/KrikbuzzLive-Backend
```

Configure the required environment variables.

Example configuration:

```properties
MYSQLHOST=localhost
MYSQLPORT=3306
MYSQLDATABASE=krikbuzz_db
MYSQLUSER=root
MYSQLPASSWORD=your_mysql_password

MONGODB_URI=your_mongodb_connection_string

JWT_SECRET=your_secure_jwt_secret

GROQ_API_KEY=your_groq_api_key
GROQ_MODEL=your_groq_model

GEMINI_API_KEY=your_gemini_api_key
```

Use your local environment configuration. Never commit actual passwords, API keys or JWT secrets.

Run the Spring Boot application.

**Windows:**

```bash
mvnw.cmd spring-boot:run
```

**Linux/macOS:**

```bash
./mvnw spring-boot:run
```

### Step 3: Frontend Setup – React.js

Open another terminal and navigate to the frontend directory:

```bash
cd frontend
```

Install dependencies:

```bash
npm install
```

Create a local `.env` file using `.env.example` as a reference.

Example frontend configuration:

```env
VITE_API_URL=http://localhost:8080
VITE_WS_URL=ws://localhost:8080/ws
VITE_DEMO_MATCH_ID=demo
```

Start the development server:

```bash
npm run dev
```

Open the local URL displayed in your terminal.

---

## 🧪 10. Testing the Application

The live application supports user registration and login.

### Suggested Evaluation Flow

1. Open the live application.
2. Register a new fan account.
3. Log in using the registered credentials.
4. Open the demo match.
5. Observe automatic ball-by-ball updates.
6. Disconnect and reconnect the network to test recovery.
7. Submit a prediction for an upcoming over.
8. Check prediction results and leaderboard.
9. Send a message through fan chat.
10. Test AI moderation using an appropriate test message.
11. Try Ask the Match.
12. Review AI commentary and the match summary.

### Test Login Credentials

Users can create their own accounts through the registration page and log in with their registered credentials.

No shared test passwords or private credentials are published in this repository.

---

## 🤖 11. AI Usage Log

The application integrates external AI services through the Spring Boot backend.

| AI Service     | Usage                   | Purpose                                                           |
| -------------- | ----------------------- | ----------------------------------------------------------------- |
| Google Gemini  | Ball-by-ball commentary | Generates contextual commentary using delivery information        |
| Groq           | Ask the Match           | Answers match-related questions using available match information |
| Groq           | Chat moderation         | Evaluates fan messages for abusive or inappropriate content       |
| AI Integration | Match summary           | Generates a match summary when requested                          |

### AI Integration Approach

- AI services are integrated into backend application workflows.
- Match-related AI responses are designed to use available application data.
- AI commentary is separated from core live scoring operations.
- Chat moderation helps prevent abusive content from entering fan conversations.

AI-generated content may require verification and is not treated as the source of truth for match scores or prediction points.

---

## 🌐 12. Deployment

The application is deployed using separate frontend and backend hosting services.

| Component           | Deployment Platform    |
| ------------------- | ---------------------- |
| React.js Frontend   | Netlify                |
| Spring Boot Backend | Railway                |
| MySQL Database      | Railway MySQL          |
| MongoDB             | MongoDB Atlas          |
| AI Services         | Google Gemini and Groq |

### Production Links

**Live Application:**
[https://krikbuzzlive-ai.netlify.app/](https://krikbuzzlive-ai.netlify.app/)

**GitHub Repository:**
[https://github.com/jayakrishna1304/KrikbuzzLive](https://github.com/jayakrishna1304/KrikbuzzLive)

**Architecture Documentation:**
[ARCHITECTURE.md](./ARCHITECTURE.md)

The production frontend communicates with the backend using HTTPS REST APIs and secure WebSocket connections.

---

## 🚀 13. Engineering Concepts Demonstrated

- Full-stack application development.
- Java and Spring Boot architecture.
- REST API development.
- Dependency Injection.
- Spring Security and JWT authentication.
- SQL database design and relationships.
- Native WebSocket communication.
- Sequence-based event recovery.
- Real-time data synchronization.
- Background match simulation.
- Prediction lifecycle and backend scoring.
- Real-time chat and rate limiting.
- AI integration using Gemini and Groq.
- AI-powered content moderation.
- Asynchronous AI processing.
- Responsive React.js frontend development.
- Full-stack cloud deployment.

---

## 🔮 14. Future Enhancements

- Redis Pub/Sub for multi-instance WebSocket scaling.
- Automatic AI innings summaries with three highlights.
- Push notifications for wickets.
- Progressive Web App support.
- Offline scorecard access.
- Advanced match analytics and historical statistics.
- Improved scalability for larger concurrent audiences.

---

## 👨‍💻 15. Developer

**Jayakrishna Musham**

Full Stack Developer | Java | Spring Boot | React.js | TypeScript | AI Integration

**GitHub:**
[https://github.com/jayakrishna1304](https://github.com/jayakrishna1304)

**Project Repository:**
[https://github.com/jayakrishna1304/KrikbuzzLive](https://github.com/jayakrishna1304/KrikbuzzLive)

**Live Application:**
[https://krikbuzzlive-ai.netlify.app/](https://krikbuzzlive-ai.netlify.app/)

---

\<p align="center">
&#x20; \<strong>🏏 Krikbuzz Live\</strong>
&#x20; \<br/>
&#x20; Every Ball. Every Prediction. Every Moment.
\</p>
