# 🎭 ImposterHunt

**ImposterHunt** is an online multiplayer social-deduction party game inspired by *Undercover / Imposter*. Players join a room using a 6-character room code, receive secret roles and words privately, discuss verbally, and vote to eliminate the Imposter.

---

## ✨ Features

- **Room Management:** Create rooms with unique 6-character codes and join from any device.
- **Secret Role & Word Assignment:** One player is randomly assigned as the **Imposter** (with a subtle hint), while **Crew** members receive the secret word.
- **Synchronized Game Phases:** Real-time polling keeps all players in sync across **Waiting Room → Secret Reveal → Discussion → Voting → Game Over**.
- **Server-Authoritative Voting:** Backend validates all votes, prevents self-voting/double-voting, tracks global vote progress (`votesCast / totalPlayers`), handles ties, and enforces elimination rules.
- **Play Again:** Host can reset the room to start a new round with all players automatically returning to the lobby.

---

## 🛠️ Tech Stack

- **Backend:** Java 21, Spring Boot, Spring Data JPA, Hibernate, MySQL, Maven
- **Frontend:** Angular 19, TypeScript, HTML, CSS

---

## 🚀 Local Setup

### 1. Database (MySQL)
Create a database named `imposter_game`:
```sql
CREATE DATABASE imposter_game;
```

### 2. Backend (`backend/`)
```powershell
cd backend
$env:DB_PASSWORD="your_mysql_password"
.\mvnw.cmd spring-boot:run
```
Backend runs on `http://localhost:8081`.

### 3. Frontend (`frontend/`)
```powershell
cd frontend
npm install
ng serve
```
Frontend runs on `http://localhost:4200`.

---

## 📡 API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/rooms/create` | Create a new room |
| `POST` | `/api/rooms/{roomCode}/join` | Join an existing room |
| `GET` | `/api/rooms/{roomCode}/players` | List players in a room |
| `POST` | `/api/rooms/{roomCode}/start` | Start the game & assign roles |
| `GET` | `/api/rooms/{roomCode}/players/{playerId}/secret` | Get a player's secret role/word |
| `GET` | `/api/rooms/{roomCode}/status` | Get current room & voting status |
| `POST` | `/api/rooms/{roomCode}/discussion` | Start discussion phase |
| `POST` | `/api/rooms/{roomCode}/voting` | Start voting phase |
| `POST` | `/api/rooms/{roomCode}/vote` | Cast a vote |
| `POST` | `/api/rooms/{roomCode}/reset` | Reset room for a new round |

---

## ☁️ Deployment

- **Backend:** Deploy `backend/` using the included `Dockerfile` (e.g., on Render) and set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `CORS_ALLOWED_ORIGINS`.
- **Frontend:** Update `frontend/src/environments/environment.prod.ts` with your hosted backend URL and deploy `frontend/` (e.g., on Vercel or Netlify).
