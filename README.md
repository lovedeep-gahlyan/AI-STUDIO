# AI-STUDIO

Production-oriented AI application patterns built with Spring AI, developed
alongside a structured Java/Spring AI learning path. Each module is a
self-contained Spring Boot app exploring one architectural concern; together
they form the foundation for a multi-provider, cost-disciplined AI platform.

**Stack (shared across modules):** Spring Boot 4.1 · Spring AI 2.0 · Java 17
**Providers:** Google Gemini (`gemini-3.6-flash` / `gemini-3.7-flash`, free tier) ·
Ollama (`llama3.2:3b` for chat, `nomic-embed-text` for embeddings, fully local)

Free-tier and local-inference providers are a deliberate constraint, not a
limitation — every module is built to run without a paid API key.

---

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
  Without this, Spring's own autoconfiguration tries to autowire a single
  `ChatModel` and becomes ambiguous the moment two provider beans exist.
- Rate-limit/unavailability detection in the resilient endpoint is intentionally
  narrow — only rate-limit-shaped failures trigger fallback; genuine errors
  (bad prompts, auth issues) still surface normally rather than being masked.

### Setup
1. Set `GOOGLE_GEMINI_API_KEY` as an environment variable (get a free key at [Google AI Studio](https://aistudio.google.com))
2. Have [Ollama](https://ollama.com) installed and running locally with `llama3.2:3b` pulled
3. `./mvnw spring-boot:run`

---

## RequestResponse

Foundational request/response patterns: multi-provider `ChatClient`
configuration with per-client system prompts, advisors, and a custom
token-usage audit advisor.

### Design notes
- `geminiChatClient` and `ollamaChatClient` beans are each built directly from
  their concrete `ChatModel` type (`GoogleGenAiChatModel`, `OllamaChatModel`)
  via `ChatClient.builder(chatModel)`, bypassing Spring AI's autoconfigured
  builder — same reasoning as `helloAI` above.
- Each client carries its own `TokenUsageAuditAdvisor` and `SimpleLoggerAdvisor`,
  plus a default system prompt scoping it to HR-policy questions only.

### Setup
Same environment requirements as `helloAI`.

---

## chatmemory

Conversation memory backed by a JDBC-persisted `ChatMemory`, so multi-turn
conversations survive across requests (and app restarts) rather than living
only in-process.

### Endpoints

| Endpoint | Description |
|---|---|
| `GET /api/chat-memory?message=...` (header `username`) | Chat with persisted per-user conversation history |

### Design notes
- `ChatMemory` is a `MessageWindowChatMemory` (last 10 messages) backed by
  `JdbcChatMemoryRepository`, storing history in a local H2 database.
- Conversation identity is keyed by the `username` header via
  `MessageChatMemoryAdvisor` + the `CONVERSATION_ID` advisor param — one
  conversation thread per username.
- Single-provider module (Gemini only), so the default autoconfigured
  `ChatClient.Builder` is left enabled — no ambiguity to disable.

### Setup
1. `GOOGLE_GEMINI_API_KEY` environment variable set
2. H2 file database path in `application.properties` is currently a hardcoded
   Windows path (`C:/Users/LOVEDEEP/chatmemory`) — update per environment
3. `./mvnw spring-boot:run`

---

## rag

Retrieval-augmented generation over a Qdrant vector store, with Ollama
handling embeddings and a choice of Gemini or Ollama handling generation —
the two concerns are fully decoupled.

### How it works
1. **Ingestion** (`RandomDataLoader`, runs at startup): ~50 sample sentences
   across several topics are embedded via Ollama's `nomic-embed-text`
   (768-dimensional vectors) and stored as points in Qdrant's `aistudio`
   collection, one vector per sentence.
2. **Query** (`RAGController`): the incoming question is embedded with the
   *same* model, Qdrant returns the top 3 semantically closest sentences
   (`similarityThreshold=0.5`), and that retrieved text is injected into the
   chat model's system prompt as grounding context before generating an answer.

### Endpoints

| Endpoint | Description |
|---|---|
| `GET /api/rag/random/chat?message=...&provider=gemini\|ollama` (header `username`) | RAG-grounded chat over the sample dataset, provider selectable per-request |

### Design notes
- **Embedding and chat models are independent.** `spring.ai.model.embedding=ollama`
  pins embeddings to local Ollama regardless of which model handles chat —
  Qdrant only needs a consistent `EmbeddingModel` bean, it doesn't care which
  provider generates the final answer.
- Two `ChatClient` beans (`geminiChatClient`, `ollamaChatClient`), each with a
  memory advisor sharing one JDBC-backed `ChatMemory`, so conversation
  history is consistent regardless of which provider answers.
- `spring.ai.chat.client.enabled=false` set, same reasoning as `helloAI`/`RequestResponse`.

### Debugging notes (real issues hit and fixed)
- **Empty Qdrant collection despite a clean startup log.** `RandomDataLoader`
  used `javax.annotation.PostConstruct` instead of `jakarta.annotation.PostConstruct`.
  Spring Boot 4 / Spring AI 2.0 is fully on the Jakarta namespace, so the old
  `javax` import is silently ignored by the lifecycle processor — no error,
  no exception, the method (and therefore all embedding/upsert calls) simply
  never runs. Collection creation still happens because that's a separate
  vector-store bean concern, initialized by `spring.ai.vectorstore.qdrant.initialize-schema=true`.
  **Fix:** use `jakarta.annotation.PostConstruct`.
- **Qdrant client/server version mismatch warning** (`io.qdrant:client` 1.17.0
  vs. server `latest`/1.19.0) — a `WARN`, not fatal, but worth pinning the
  Docker image to a matching minor version (e.g. `qdrant/qdrant:v1.17.1`) for
  hygiene and to rule it out as a variable when debugging.
- **gRPC vs REST blind spot:** Qdrant's container logs only show REST traffic
  (port 6333) by default. The Java client's actual reads/writes go over gRPC
  (port 6334) and won't appear in those logs — use
  `curl http://localhost:6333/collections/aistudio` or enable
  `logging.level.io.qdrant=DEBUG` / `logging.level.org.springframework.ai.vectorstore.qdrant=DEBUG`
  to see what's actually happening, rather than trusting container logs alone.

### Setup
1. `GOOGLE_GEMINI_API_KEY` environment variable set
2. Ollama running locally with `llama3.2:3b` and `nomic-embed-text` pulled
3. Qdrant running via Docker Compose (`compose.yml`, ports `6333`/`6334`)
4. `./mvnw spring-boot:run`

---
---
## RAG Web-search

A second RAG mode that uses live web search instead of a vector store. Key pieces:
- WebSearchDocumentRetriever: custom DocumentRetriever calling the Tavily search API and mapping hits -> Document (text, metadata: title,url, score).
- Chat client bean: webSearchRAGChatClient built with RetrievalAugmentationAdvisor that uses the retriever (built via WebSearchDocumentRetriever.builder()).
- Required env var: TAVILY_SEARCH_API (Bearer API key for https://api.tavily.com).
- Endpoint: GET /api/rag/web-search/chat?message=... (header `username`) � uses the RAG-enabled web-search chat client.
- Builder methods used: MessageChatMemoryAdvisor.builder(...), WebSearchDocumentRetriever.builder().restClientBuilder(...).maxResults(...).build(), RetrievalAugmentationAdvisor.builder().documentRetriever(...).build(), ChatClient.builder(...).defaultAdvisors(...).build().

Quick example:
curl -H "username: alice" "http://localhost:8080/api/rag/web-search/chat?message=What%20is%20Spring%20AI%3F"
