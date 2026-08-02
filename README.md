# AI-STUDIO

Production-oriented AI application patterns built with Spring AI, developed
alongside a structured Java/Spring AI learning path.

## helloAI

A provider-agnostic chat service — the same `ChatClient` interface backed by
either a hosted model (Google Gemini) or a fully local model (Ollama),
selectable independently via config, with automatic failover between them.

**Why this matters:** most teams hardcode a single AI vendor into their
integration code. This pattern lets you swap providers without touching
business logic — useful for cost optimization, data-residency requirements
(local-only inference via Ollama), or simply avoiding vendor lock-in. Adding
automatic failover on top means a hosted-API rate limit doesn't take the
whole service down.

### Endpoints

| Endpoint | Description |
|---|---|
| `GET /api/gemini/chat?message=...` | Routes directly to Gemini |
| `GET /api/ollama/chat?message=...` | Routes directly to local Ollama |
| `GET /api/chat?provider=gemini\|ollama&message=...` | Single endpoint, provider chosen per-request |
| `GET /api/chat/resilient?message=...` | Tries Gemini first, automatically falls back to local Ollama if Gemini is rate-limited or unavailable |

### Design notes
- `ChatClient` beans are exposed per-provider (`geminiChatClient`, `ollamaChatClient`)
  and injected into the controller via a `Map<String, ChatClient>`, keyed by
  provider name — adding a new provider later means adding one bean and one
  map entry, not rewriting the controller.
- `spring.ai.chat.client.enabled=false` is set to avoid Spring AI's autoconfigured
  default `ChatClient.Builder` bean colliding with multiple `ChatModel` beans.
- Rate-limit/unavailability detection in the resilient endpoint is intentionally
  narrow — only rate-limit-shaped failures trigger fallback; genuine errors
  (bad prompts, auth issues) still surface normally rather than being masked.

### Stack
Spring Boot 4.1 · Spring AI 2.0 · Java 17 · Gemini (`gemini-3.6-flash`) · Ollama (`llama3.2:3b`)

### Setup
1. Set `GOOGLE_GEMINI_API_KEY` as an environment variable (get a free key at [Google AI Studio](https://aistudio.google.com))
2. Have [Ollama](https://ollama.com) installed and running locally with `llama3.2:3b` pulled
3. `./mvnw spring-boot:run`