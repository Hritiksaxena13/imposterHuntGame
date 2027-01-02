# 🎭 ImposterHunt

**ImposterHunt** is an online multiplayer & pass-and-play social-deduction party game inspired by *Undercover / Imposter*. Players can either join a room from any device using a 6-character code or play together on a single device.

🌐 **Live Demo:** [https://imposter-hunt-game.vercel.app](https://imposter-hunt-game.vercel.app)

---

## ✨ Features

- **Play Online (Multiplayer):** Create rooms with unique 6-character codes and play across multiple devices with real-time synchronized polling.
- **Pass & Play (1 Device):** Add 3–12 players on a single device with safe hand-off screens, private role/word reveals, and group voting.
- **95+ Words Across 8 Categories:** Loaded from [words.txt](backend/src/main/resources/words.txt) via `WordService`—Crew members see the secret word & category, while the Imposter gets the category and a balanced hint.
- **Server-Authoritative Voting & Host Controls:** Backend validates all votes, enforces host-only actions (`/start`, `/discussion`, `/voting`, `/reset`), handles ties, locks eliminated players out of future rounds, and detects Crew/Imposter wins.
- **Play Again & Celebrations:** Winners see a confetti celebration banner, and the host can reset the room for a new round with all players automatically returning to the lobby.

---

## 🛠️ Tech Stack

- **Backend:** Java 21, Spring Boot, Spring Data JPA, Hibernate, MySQL (TiDB Cloud), Maven, Docker
- **Frontend:** Angular 19, TypeScript, HTML, CSS
- **Testing:** JUnit 5, Mockito, Spring MockMvc
- **Hosting:** Vercel (Frontend), Render (Backend), TiDB Cloud (MySQL)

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

## 🧪 Running Tests

Run the backend JUnit 5 + MockMvc unit tests from `backend/`:
```powershell
.\mvnw.cmd test "-Dtest=RoomControllerTest,WordServiceTest"
```
- `RoomControllerTest` (8 tests): room creation, host authorization, imposter assignment, vote validation, ties, and Crew/Imposter win conditions.
- `WordServiceTest` (1 test): verifies `words.txt` loading, categories, and hints.

---

## 📡 API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/health` | Health check endpoint |
| `POST` | `/api/rooms/create` | Create a new room |
| `POST` | `/api/rooms/{roomCode}/join` | Join an existing room |
| `GET` | `/api/rooms/{roomCode}/players` | List players in a room |
| `POST` | `/api/rooms/{roomCode}/start` | Start the game & assign roles (Host only) |
| `GET` | `/api/rooms/{roomCode}/players/{playerId}/secret` | Get a player's secret role, word, category & hint |
| `GET` | `/api/rooms/{roomCode}/status` | Get current room & voting status |
| `POST` | `/api/rooms/{roomCode}/discussion` | Start discussion phase (Host only) |
| `POST` | `/api/rooms/{roomCode}/voting` | Start voting phase (Host only) |
| `POST` | `/api/rooms/{roomCode}/vote` | Cast a vote |
| `POST` | `/api/rooms/{roomCode}/reset` | Reset room for a new round (Host only) |

---

Built by **Hritik Saxena**
