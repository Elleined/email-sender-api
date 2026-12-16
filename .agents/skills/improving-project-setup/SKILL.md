---
name: improving-project-setup
description: Use when asked to audit or improve a project's reliability, onboarding, or setup—especially for non-technical users, new teammates, or first-time contributors.
---

# Improving Project Setup & Reliability

## Overview

Turn any repository into a reliable, one-step-to-run project that a non-technical user can start and verify without guessing, while keeping every suggestion grounded in the actual codebase.

## Workflow

1. **Stay read-only when asked to "suggest".** Inspect the repo first; do not edit files unless the user asks you to apply changes.
2. **Audit the actual codebase before suggesting.** Check entrypoints, config/env files, `Dockerfile`/Compose, build scripts, CI, and error/startup handling. Never suggest features that already exist or cite unverified files.
3. **Evaluate against both pillars** (Non-Technical Setup + Reliability) using the checklist below.
4. **Deliver prioritized, concrete edits.** Rank by impact (High / Medium / Low). For each suggestion, state:
   - **File(s) affected** (exact path or new file name)
   - **Current friction or risk** (in plain English first, technical detail second)
   - **Concrete edit** (what to change or add)
   - **Non-technical payoff** (how it removes a manual step or silent failure)
5. **End with a clear next step** offering to implement the top recommendations.

## Audit Checklist

| Pillar | What to Check | Target Outcome |
|---|---|---|
| **Zero-Friction Setup** | `.env` handling, Compose/containers, local runtime requirements | One command or double-click script (`start.sh` / `start.bat`) with safe defaults; no manual IDE plugin or host folder prep |
| **Non-Technical UX** | `README.md`, error messages, root URL `/` | Plain-English "Quick Start (No Coding Required)", pre-flight tool checks with install links, friendly status/docs landing page |
| **Fail-Fast Startup** | Env vars, paths, ports, permissions, external services | App fails immediately at boot with an actionable human-readable message instead of crashing on first user request |
| **Health & Observability** | `/health` endpoint, Docker `healthcheck`, logs | Health check verifies real dependencies (disk/DB/writability), not just HTTP 200 |
| **Runtime Safety** | Streams, file writes, timeouts, memory limits, error handlers | `try-with-resources`/cleanup, atomic writes, bounded memory, proper HTTP status codes without leaking internal paths |
| **Build & CI Hygiene** | `Dockerfile`, `.gitignore`, tests, image tags | Self-contained builds, clean test teardown, pinned/SHA tags alongside `latest` |

## Common Mistakes

- **Jargon-only advice:** Explaining *how* to fix code (`ApplicationRunner`, `UID/GID`) without addressing *who* runs it (a non-technical user needs a launcher script, defaults, and plain-English instructions).
- **Flat, unprioritized lists:** Dumping 15 equal items instead of highlighting the 2–3 high-impact fixes first.
- **Unverified suggestions:** Recommending health checks, `.env.example`, or CI steps without checking if they already exist.
- **Premature editing:** Modifying files when the user only asked for suggestions.
