# ADR 0005 · On-device AI with graceful degradation

Date: 2026-12-03 · Status: accepted

## Decision
`AiService` picks the engine per call:
1. A rule learned from the user's own corrections always wins (the user already told us).
2. Gemini Nano (ML Kit GenAI Prompt API `1.0.0-beta4`) when `checkStatus()` is `AVAILABLE`.
   Output is untrusted text: one JSON object is extracted and the category must belong to a
   closed list; anything else falls back.
3. Keyword rules / Spanish templates otherwise.

Prompts stay under a 3000-token budget (Nano's limit is 4000) and contain sanitized, truncated user
text. Every run records engine, latency, token estimate and whether the user kept the suggestion
(`AiRun`), which feeds the Diagnostics screen and the README metrics.
