# 🏏 Krikbuzz Live – Real-Time Cricket Match Centre with AI

<p align="center">
  <strong>Every Ball. Every Prediction. Every Moment.</strong>
</p>

<p align="center">
  <a href="https://krikbuzzlive-ai.netlify.app/">🌐 Live Demo</a> |
  <a href="https://github.com/jayakrishna1304/KrikbuzzLive">📂 GitHub Repository</a>
</p>

---

## 📌 About the Project

Krikbuzz Live is a full-stack, real-time cricket match centre designed to bring cricket fans together through live match updates, AI-powered features, predictions, leaderboards and fan conversations.

The application features an always-live demo cricket match that automatically generates deliveries and broadcasts updates to connected users using WebSockets.

Fans can follow every ball, predict the runs of the upcoming over, compete on leaderboards, chat with other fans and interact with AI for match insights.

The project is developed using **Java, Spring Boot, React.js, TypeScript, MySQL, MongoDB, Native WebSockets, Google Gemini AI and Groq AI.**

### 🌐 Live Application

**Live Website:** https://krikbuzzlive-ai.netlify.app/

**GitHub Repository:** https://github.com/jayakrishna1304/KrikbuzzLive

---

## ✨ Key Features

### 🏏 1. Real-Time Cricket Match Centre

- Always-live demo match with match ID `demo`.
- Automatic ball simulator.
- Live scoreboard displaying runs, wickets, overs and run rate.
- Ball-by-ball delivery updates.
- Two-innings match flow.
- Automatic match completion and winner details.
- Real-time scoreboard synchronization.

### ⚡ 2. WebSocket-Based Real-Time Communication

- Native WebSocket implementation.
- Live match updates delivered to connected users.
- Match-specific WebSocket connections.
- Sequence-number-based delivery tracking.
- Automatic reconnection support.
- Missed-ball recovery after network disconnection.
- Ordered delivery replay before continuing live updates.

### 🎯 3. AI-Assisted Fan Predictions

Fans can predict the total runs scored in the upcoming over.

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

- Correct prediction: 10 points.
- Adjacent prediction: 3 points.

### 🏆 4. Live Leaderboard

- Displays fan rankings based on prediction performance.
- Backend-driven points calculation.
- Updates as predictions are evaluated.
- Tracks user prediction performance.

### 💬 5. Real-Time Fan Chat

- Match-based fan communication.
- Real-time chat experience.
- Persistent chat messages.
- Rate limiting of 5 messages per 10 seconds.
- AI-powered chat moderation.

### 🤖 6. AI-Powered Features

#### Gemini AI – Ball-by-Ball Commentary

- Generates AI commentary for every delivery.
- Uses ball information as the basis for commentary.
- AI commentary processing is separated from the live scoring flow.

#### Groq AI – Ask the Match

- Allows fans to ask questions about the ongoing match.
- Provides match-related information and insights.
- Uses available match data to answer questions.
- Designed to avoid inventing unsupported match statistics.

#### Groq AI – Chat Moderation

- AI-powered moderation of fan chat messages.
- Checks messages for abusive or inappropriate content.
- Blocks messages identified as violating moderation rules.
- Integrated with the backend chat API.
- Returns HTTP 422 when a message is rejected by moderation.

#### AI Match Summary

- Generates an AI-powered match summary when requested.
- Provides a conversational overview of match information.
- Helps fans understand important match events.

### 🔐 7. Authentication and Authorization

- User registration and login.
- Spring Security integration.
- JWT-based authentication.
- Password encryption.
- Role-based authorization.
- Protected backend endpoints.

### 📱 8. Responsive User Interface

- Developed using React.js and TypeScript.
- Mobile-responsive interface.
- Interactive match centre.
- Loading and error handling.
- Prediction status indicators and animations.
- Real-time frontend updates.

---

## 🛠️ Technology Stack

| Category | Technologies |
|---|---|
| Frontend | React.js, TypeScript |
| Frontend Build Tool | Vite |
| Backend | Java, Spring Boot |
| Security | Spring Security, JWT |
| Database | MySQL |
| AI Data Storage | MongoDB Atlas |
| Real-Time Communication | Native WebSockets |
| AI Commentary | Google Gemini |
| AI Q&A | Groq |
| AI Moderation | Groq |
| Backend Build Tool | Maven |
| Deployment | Railway, Netlify |
| Version Control | Git, GitHub |

---

## 🏗️ System Architecture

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

- **React.js Frontend:** Provides the user interface and communicates with backend services.
- **Spring Boot Backend:** Handles business logic, authentication, match management, predictions, chat and AI integration.
- **REST APIs:** Manage application requests and responses.
- **WebSocket Hub:** Delivers real-time match updates.
- **Ball Simulator:** Generates deliveries for the continuously running demo match.
- **MySQL:** Stores relational application data.
- **MongoDB:** Stores AI-related application data.
- **Gemini AI:** Generates ball-by-ball commentary.
- **Groq AI:** Powers Ask the Match and AI chat moderation.

---

## 🔄 How WebSocket Reconnection Works

Krikbuzz Live uses sequence numbers to track ball-by-ball deliveries.

Each delivery receives an increasing sequence number.

Example WebSocket connection:

```text
/ws?matchId=demo&since=105
```

### Reconnection Flow

1. The frontend remembers the last successfully received ball sequence number.
2. When the network disconnects, the client attempts to reconnect.
3. The client sends its match ID and last received sequence number.
4. The backend retrieves missed deliveries.
5. Missed deliveries are replayed in sequence order.
6. The client continues receiving live updates.

This approach helps users recover missed match updates after temporary network interruptions.

---

## 🗄️ Database Design

### MySQL

Used for relational application data, including:

- Users and authentication-related data.
- Matches and players.
- Match innings.
- Ball-by-ball deliveries.
- Predictions and prediction results.
- Leaderboard-related information.
- Fan chat data.

### MongoDB

Used for AI-related application data.

---

## 📂 Project Structure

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
│   └── vite.config.ts
│
└── README.md
```

---

## ⚙️ Local Installation and Setup

### 📋 Prerequisites

**Backend**
- Java JDK (version compatible with the project).
- Spring Boot.
- Maven.
- MySQL.
- MongoDB connection.

**Frontend**
- React.js.
- TypeScript.
- Node.js and npm (required to install dependencies and run the React application).

**AI Services**
- Google Gemini API Key.
- Groq API Key.

**Development Tools**
- IntelliJ IDEA or Eclipse.
- Visual Studio Code.
- Git and GitHub.

### 1. Clone the Repository

```bash
git clone https://github.com/jayakrishna1304/KrikbuzzLive.git

cd KrikbuzzLive
```

### 2. Backend Setup – Spring Boot

Navigate to the backend directory:

```bash
cd backend/KrikbuzzLive-Backend
```

Configure the required environment variables for the database, authentication and AI services.

**Backend Environment Variables:**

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

Run the Spring Boot application:

**Linux / macOS:**

```bash
./mvnw spring-boot:run
```

**Windows:**

```bash
mvnw.cmd spring-boot:run
```

### 3. Frontend Setup – React.js

Open another terminal and navigate to the frontend directory:

```bash
cd frontend
```

Install the required dependencies:

```bash
npm install
```

Create a `.env` file in the frontend directory:

```env
VITE_API_URL=http://localhost:8080
VITE_WS_URL=ws://localhost:8080/ws
VITE_DEMO_MATCH_ID=demo
```

Start the React development server:

```bash
npm run dev
```

Open the local URL displayed in your terminal.

---

## 🌐 Deployment

The application is deployed using the following services:

| Component | Deployment Platform |
|---|---|
| React.js Frontend | Netlify |
| Spring Boot Backend | Railway |
| MySQL Database | Railway MySQL |
| MongoDB | MongoDB Atlas |
| AI Services | Google Gemini and Groq |

### Production Environment

**Frontend:** https://krikbuzzlive-ai.netlify.app/

**Backend:** Hosted on Railway.

The frontend communicates with the deployed backend through HTTPS REST APIs and secure WebSockets.

---

## 🚀 Engineering Concepts Demonstrated

- Full-stack application development.
- Java and Spring Boot application architecture.
- REST API development.
- Dependency Injection and Spring Security.
- JWT authentication and authorization.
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

---

## 🔮 Future Enhancements

- Redis Pub/Sub for multi-instance WebSocket scaling.
- Automatic AI innings summaries with three highlights.
- Push notifications for wickets.
- Progressive Web App support.
- Offline scorecard access.
- Advanced match analytics and historical statistics.

---

## 👨‍💻 Developer

**Jayakrishna Musham**

Full Stack Developer | Java | Spring Boot | React.js | TypeScript | AI Integration

**GitHub:** https://github.com/jayakrishna1304

**Project Repository:** https://github.com/jayakrishna1304/KrikbuzzLive

**Live Application:** https://krikbuzzlive-ai.netlify.app/

---

<p align="center">
  <strong>🏏 Krikbuzz Live</strong>
  <br/>
  Every Ball. Every Prediction. Every Moment.
</p>
