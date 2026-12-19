# Shobhit GPT

An AI assistant for Shobhit Institute of Engineering & Technology (Shobhit University), Meerut. Students and visitors can ask questions in a chat interface and get answers grounded in university data, using a locally hosted LLM.

Built with a Spring Boot backend, a React frontend, Ollama for LLM inference, pgvector for retrieval-augmented generation (RAG), and n8n as automation middleware.

<!-- Add a screenshot or demo GIF here: -->
<!-- ![Shobhit GPT chat screen](docs/screenshot-chat.png) -->

## Features

- **Chat with university knowledge.** Answers use RAG over documents you ingest into a vector database.
- **Image questions.** Upload an image with a question and get an answer from a vision model (`llava:7b`).
- **Persistent chat history** stored in PostgreSQL.
- **Asynchronous responses.** Chat requests return a job ID that the client polls, so long generations don't block the UI.
- **JWT authentication** with user registration and login.
- **Rate limiting** backed by Redis (11th message within a minute returns HTTP 429).
- **Health endpoints** for the database, Redis and Ollama.
- **One-command deployment** with Docker Compose.

## Tech stack

| Layer | Technology |
|-------|-----------|
| Frontend | React, served by Nginx |
| Backend | Java, Spring Boot |
| LLM inference | Ollama (`llama3.2`, `llava:7b`) |
| Embeddings | Ollama (`nomic-embed-text`) |
| Database | PostgreSQL with pgvector |
| Queue and rate limiting | Redis |
| Automation | n8n |
| Deployment | Docker, Docker Compose |

## Architecture

```
Browser → Nginx (port 3000)
           ├── /          → React SPA
           └── /api/*     → Spring Boot (port 8080)
                           ├── Ollama (host:11434) — LLM inference
                           ├── PostgreSQL + pgvector — chat history + RAG
                           └── Redis — job queue + rate limiting
```

**Chat flow**

1. The client sends a message to `POST /api/chat` and receives a `jobId`.
2. The backend queues the job in Redis and processes it with Ollama, using context retrieved from pgvector.
3. The client polls `GET /api/chat/status/{jobId}` until the response is ready.

## Getting started

### Prerequisites

- Docker and Docker Compose
- [Ollama](https://ollama.com) installed and running on the host:
  ```bash
  ollama serve
  ```
- The required models:
  ```bash
  ollama pull llama3.2
  ollama pull nomic-embed-text
  ollama pull llava:7b
  ```

### Configuration

Copy the example environment file and fill in the secrets:

```bash
cp .env.example .env
```

| Variable | Description |
|----------|-------------|
| `DB_PASSWORD` | PostgreSQL password |
| `REDIS_PASSWORD` | Redis password |
| `JWT_SECRET` | Secret used to sign JWTs. Use a long random string. |
| `N8N_PASSWORD` | n8n admin password |

Never commit your `.env` file.

### Run the stack

```bash
docker compose up --build -d
```

Then open <http://localhost:3000>.

### Ingest knowledge

Load university data into the RAG vector database. The backend must be running first.

```bash
python3 ingest_knowledge.py
```

## API reference

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/auth/register` | No | Register a new user |
| POST | `/api/auth/login` | No | Log in and receive a JWT |
| POST | `/api/chat` | JWT | Send a message and receive a `jobId` |
| GET | `/api/chat/status/{jobId}` | JWT | Poll for the response |
| GET | `/api/chat/history` | JWT | Retrieve chat history |
| POST | `/api/admin/ingest` | JWT | Ingest a document into RAG |
| GET | `/api/health` | No | Overall system status |
| GET | `/api/health/db` | No | Database health |
| GET | `/api/health/redis` | No | Redis health |
| GET | `/api/health/ollama` | No | Ollama health |

Authenticated requests send the token as `Authorization: Bearer <token>`.

## Verify your setup

- [ ] `docker compose up -d` starts all containers (frontend, backend, postgres, redis)
- [ ] <http://localhost:3000> shows the login page
- [ ] Registering a user redirects to the chat screen
- [ ] Sending a message shows "thinking..." and then a response
- [ ] Uploading an image with a question returns an answer about the image
- [ ] `GET /api/health` returns `{"status":"UP","timestamp":"..."}`
- [ ] `GET /api/health/db`, `/api/health/redis` and `/api/health/ollama` each return `{"status":"UP"}`
- [ ] Sending 11 messages in one minute returns HTTP 429 on the 11th

## Development

```bash
# Backend (hot reload)
cd backend && mvn spring-boot:run

# Frontend (hot reload)
cd frontend && npm run dev

# Infrastructure only
docker compose up -d postgres redis n8n
```

## Troubleshooting

- **Health check for Ollama fails.** Make sure `ollama serve` is running on the host and that the models above are pulled.
- **Backend can't connect to the database or Redis.** Check that the passwords in `.env` match, then restart with `docker compose up --build -d`.
- **Image questions fail.** Confirm `llava:7b` is pulled.

## Roadmap

- [ ] Add screenshots and a demo GIF
- [ ] Add automated tests and a CI workflow
- [ ] Add citations that show which document an answer came from

## Contributing

Issues and pull requests are welcome. For larger changes, please open an issue first to discuss what you'd like to change.

## License

Add a license file (for example MIT) and name it here.

## Author

**Harsh Raj**
[GitHub](https://github.com/harshraj005) · [LinkedIn](https://www.linkedin.com/in/harshraj0005)
