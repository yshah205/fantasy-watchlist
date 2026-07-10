# Fantasy Football Draft Watchlist

A full-stack fantasy football draft companion. It imports every fantasy-relevant NFL player from the [Sleeper API](https://docs.sleeper.com/) into MySQL, tracks trending adds/drops, and gives you a fast UI to search, filter, and keep draft notes on players.

## Features

- **One-click player sync** — imports 1,700+ NFL players (QB / RB / WR / TE / K / DEF) from the Sleeper API
- **Trending data** — refresh trending player adds from Sleeper to spot risers before your draft
- **Search & filter** — instant name search with position filtering
- **Draft notes** — click any player for a detail view and save your own scouting notes

## Tech Stack

- **Backend:** Java, Spring Boot (`JdbcTemplate`, `RestClient`), MySQL
- **Frontend:** React (Vite)

## API

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/admin/import/sleeper` | Import all NFL players from Sleeper |
| POST | `/api/admin/refresh/trending` | Refresh trending player data |
| GET | `/api/players` | List players |
| GET | `/api/players/{id}/detail` | Player detail |
| PUT | `/api/players/{id}/notes` | Save draft notes for a player |

## Local Development

Backend (requires MySQL running):

```bash
cd backend
./mvnw spring-boot:run   # http://localhost:8080
```

Frontend:

```bash
cd frontend
npm install
npm run dev              # http://localhost:5173
```
