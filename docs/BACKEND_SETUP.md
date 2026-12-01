# Backend Proxy & AI Provider Setup

**Hey Assistant** never embeds AI provider API keys inside the Android APK. All cloud AI requests flow through the Node.js proxy in `backend/`.

## 1. Local Development Setup

1. Open a terminal in `backend/`.
2. Copy `.env.example` to `.env`:
   ```bash
   cp .env.example .env
   ```
3. Configure your provider in `.env` (or environment variables):
   - **Google Gemini**:
     ```env
     AI_PROVIDER=gemini
     GEMINI_API_KEY=your_gemini_api_key_here
     GEMINI_MODEL=gemini-2.5-flash
     ```
   - **OpenAI**:
     ```env
     AI_PROVIDER=openai
     OPENAI_API_KEY=your_openai_api_key_here
     OPENAI_MODEL=gpt-4o-mini
     ```
   - **Local Mock Mode (no API key required)**:
     ```env
     AI_PROVIDER=mock
     ```
4. Start the server:
   ```bash
   node src/server.mjs
   ```
5. Verify health:
   ```bash
   curl http://localhost:8787/v1/health
   ```

## 2. Connecting the Android App

- **Android Emulator**: Open **Settings → AI Provider Configuration** in Hey Assistant and set **HTTPS Backend Proxy URL** to:
  `http://10.0.2.2:8787/v1`
  *(Loopback cleartext for `10.0.2.2` and `localhost` is permitted in `network_security_config.xml` strictly for local testing.)*
- **Physical Android Device / Production**: Deploy `backend/` to any HTTPS host (Cloud Run, Fly.io, Render, Railway, or your own reverse-proxied VPS with TLS) and set:
  `https://your-domain.example/v1`

## 3. Built-in Security Controls

- Environment-variable-only secrets (`.env` is gitignored).
- Per-IP sliding-window rate limiting (`RATE_LIMIT_MAX_REQUESTS`, `RATE_LIMIT_WINDOW_MS`, returns HTTP `429` with `Retry-After`).
- Request payload size cap (`64 KB`) and turn/character validation.
- Upstream timeout protection (`UPSTREAM_TIMEOUT_MS=25000`) via `AbortController`.
- Android client enforces HTTPS for all non-loopback hosts.
