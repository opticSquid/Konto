# Konto — Business Requirements Document & Backlog

**Project name:** Konto
**Type:** Open Banking / Core Banking platform (resume showcase project)
**Target audience:** ING, ABN AMRO, Rabobank, NN Group, Deutsche Bank, BNP Paribas
**Process:** Agile, tracked via GitHub Projects (Kanban-style board)

---

## 0. How this document fits into the real workflow

This mirrors how a real product team moves from strategy to an individual developer's ticket:

1. **Roadmap** — leadership sets a direction ("build an Open Banking platform"). Not detailed here since you're both the PM and the dev.
2. **BRD (this document, Sections 1-5)** — the *why*, *who*, and *what's in/out of scope*. No implementation detail on purpose — that room is left for engineering design.
3. **Epics (Section 6)** — the BRD broken into large system components, each too big for one sprint.
4. **User stories (Section 7)** — each epic broken into sprint-sized tickets with acceptance criteria, ready to paste into GitHub Issues. This is the backlog-refinement output.
5. **Sprint planning (Section 9)** — pulling a realistic slice of the backlog into an actual working period.
6. **Board execution (Section 8)** — how tickets move once you start.

Read top to bottom once, then live mostly in Section 7 (backlog) and your GitHub Project board day to day.

---

## 1. Vision Statement

Konto is a cloud-native, event-driven core banking platform that lets retail customers manage accounts and payments, exposes their data to authorized third parties under an Open Banking / PSD2-style consent model, and uses AI both behind the scenes (real-time fraud detection) and in front of the customer (a conversational banking assistant).

## 2. Business Objectives

- BO1: Demonstrate production-grade event-driven microservice architecture (Kafka, outbox pattern)
- BO2: Demonstrate regulated Open Banking / PSD2 API design (OAuth2, consent management)
- BO3: Demonstrate polyglot backend competence (Java/Spring WebFlux + Kotlin/coroutines + Node.js)
- BO4: Demonstrate applied AI in a financial context (fraud/anomaly detection + LLM assistant)
- BO5: Demonstrate cloud-native operations (Docker, Kubernetes, observability, resilience)
- BO6: Produce a portfolio artifact credible enough to reference directly in interviews at the six target banks

## 3. Personas

| Persona | Role | Goals |
| --- | --- | --- |
| **Priya** — Retail Customer | End user of the mobile/web banking app | Check balances, make payments, ask the AI assistant about her spending |
| **Alex** — TPP Developer | Third-party developer integrating via the Open Banking API | Register an app, obtain consent, call account/payment APIs securely |
| **Mia** — Fraud & Ops Analyst | Bank-side operator | Review flagged transactions, approve/reject, monitor system health |
| **Daniel** — Compliance Officer | Oversees regulatory posture | Audit consent records, view access logs, ensure PSD2-style compliance |
| **Sam** — Platform Engineer | Deploys and operates the system | Deploy services, monitor dashboards, respond to incidents |

## 4. Scope

**In scope:** account management, ledger, payments, Kafka event backbone, Open Banking gateway with consent flow, fraud/anomaly detection service, LLM banking assistant, admin/ops console, observability stack, Kubernetes deployment.

**Out of scope (for now):** real money movement/regulatory licensing, multi-currency FX, real KYC/AML identity verification (simulated only), mobile native apps (web-responsive only).

## 5. Non-Functional Requirements

- **Security:** OAuth2 for all external API access, encrypted secrets, no plaintext credentials
- **Resilience:** circuit breakers on all inter-service calls; system degrades gracefully if Kafka or a downstream service is unavailable
- **Observability:** metrics, structured logs, and traces available for every service
- **Scalability:** stateless services, horizontally scalable via Kubernetes
- **Documentation:** every service ships with a README explaining its role and key design decisions

---

## 6. Epics

| ID | Epic | Summary |
| --- | --- | --- |
| EPIC-1 | Core Ledger & Accounts | Account creation, balances, double-entry ledger |
| EPIC-2 | Payments Service | Payment initiation, status tracking, idempotency |
| EPIC-3 | Event Backbone | Kafka topics, schemas, outbox pattern |
| EPIC-4 | Open Banking Gateway | OpenAPI spec, OAuth2, PSD2-style consent |
| EPIC-5 | Fraud & Anomaly Detection | Real-time ML scoring on the transaction stream |
| EPIC-6 | AI Banking Assistant | RAG-based natural language query over account data |
| EPIC-7 | Platform & Observability | Docker, Kubernetes, metrics, resilience |
| EPIC-8 | Frontend | Customer dashboard (React) + ops console (Angular) |

---

## 7. Backlog — Jira-style tickets (prefix: KTO-)

Each ticket below is ready to paste into a GitHub Issue (or Jira). Work top-to-bottom within an epic; epics are roughly sequential (EPIC-3's schemas are needed before EPIC-2 can emit events, so read the whole backlog before starting).

### EPIC-1: Core Ledger & Accounts

**KTO-1 — Set up Account Service skeleton**

- Type: Task | Points: 2 | Labels: `backend`, `java`, `setup`
- Description: As a developer, I want a Spring WebFlux project scaffolded with R2DBC + PostgreSQL so that I have a working base for account APIs.
- Acceptance Criteria:
  - Project builds and runs locally via Docker Compose
  - `/actuator/health` returns 200
  - Connects to a local Postgres instance via R2DBC

**KTO-2 — Create account**

- Type: Story | Points: 3 | Labels: `backend`, `api`
- Description: As Priya, I want to open a new account so that I can start using the platform.
- Acceptance Criteria:
  - `POST /accounts` creates an account with a unique IBAN-style identifier and zero balance
  - Returns 201 with the account resource
  - Rejects duplicate account creation for the same customer + currency

**KTO-3 — Retrieve account & balance**

- Type: Story | Points: 2 | Labels: `backend`, `api`
- Description: As Priya, I want to view my account balance so that I know how much money I have.
- Acceptance Criteria:
  - `GET /accounts/{id}` returns current balance and metadata
  - Returns 404 for unknown account IDs

**KTO-4 — Double-entry ledger model**

- Type: Story | Points: 5 | Labels: `backend`, `domain-design`
- Description: As the system, I need every balance change recorded as a double-entry ledger transaction so that the books always balance and history is auditable.
- Acceptance Criteria:
  - Every transaction writes two ledger entries (debit + credit) atomically
  - Sum of all entries per account always reconciles to the account balance
  - Ledger entries are immutable (append-only)

**KTO-5 — Transaction history endpoint**

- Type: Story | Points: 2 | Labels: `backend`, `api`
- Description: As Priya, I want to see my transaction history so that I can review my activity.
- Acceptance Criteria:
  - `GET /accounts/{id}/transactions` supports pagination and date filtering

---

### EPIC-2: Payments Service (Kotlin)

**KTO-6 — Set up Payments Service skeleton (Kotlin)**

- Type: Task | Points: 2 | Labels: `backend`, `kotlin`, `setup`
- Description: As a developer, I want a Kotlin + coroutines Spring Boot service scaffolded so that payment logic has a dedicated home.
- Acceptance Criteria: builds, runs, health check passes, uses coroutines (not blocking calls) for I/O

**KTO-7 — Initiate payment**

- Type: Story | Points: 5 | Labels: `backend`, `kotlin`, `api`
- Description: As Priya, I want to initiate a payment to another account so that I can move money.
- Acceptance Criteria:
  - `POST /payments` accepts an idempotency key header; duplicate keys return the original result, not a duplicate payment
  - Validates sufficient balance before accepting
  - Payment starts in `PENDING` state

**KTO-8 — Payment status state machine**

- Type: Story | Points: 3 | Labels: `backend`, `kotlin`
- Description: As the system, I need payments to move through a defined state machine (`PENDING → PROCESSING → COMPLETED/FAILED`) so that status is always consistent.
- Acceptance Criteria: illegal state transitions are rejected; each transition is logged

**KTO-9 — Emit payment events to Kafka**

- Type: Story | Points: 3 | Labels: `backend`, `kafka` | Depends on: KTO-13
- Description: As the event backbone, I need the Payments Service to publish `payment.initiated` and `payment.completed` events so that downstream services (fraud, notifications) can react.
- Acceptance Criteria: events conform to the Avro schema from KTO-13; publish failure does not silently drop the payment (outbox pattern)

---

### EPIC-3: Event Backbone (Kafka)

**KTO-10 — Stand up local Kafka + schema registry**

- Type: Task | Points: 2 | Labels: `infra`, `kafka`
- Description: As a developer, I want Kafka and a schema registry running locally via Docker Compose so that services can publish/consume events.

**KTO-11 — Define core event schemas**

- Type: Task | Points: 3 | Labels: `kafka`, `design`
- Description: As the platform, I need Avro schemas for `account.updated`, `payment.initiated`, `payment.completed`, and `fraud.flagged` so that all services agree on event structure.
- Acceptance Criteria: schemas registered in the schema registry; backward-compatible evolution rules documented

**KTO-12 — Implement outbox pattern in Account Service**

- Type: Story | Points: 5 | Labels: `backend`, `kafka`
- Description: As the system, I need database writes and event publication to be atomic so that we never have a DB update without a corresponding event (or vice versa).
- Acceptance Criteria: uses an outbox table + a relay process/CDC-style publisher; verified under simulated Kafka downtime

**KTO-13 — Payment event schema** *(referenced by KTO-9)*

- Type: Task | Points: 1 | Labels: `kafka`, `design`
- Description: Define and register the `payment.initiated`/`payment.completed` Avro schemas.

---

### EPIC-4: Open Banking Gateway

**KTO-14 — OpenAPI spec for external APIs**

- Type: Task | Points: 3 | Labels: `api-design`, `documentation`
- Description: As Alex (TPP developer), I want a published OpenAPI spec so that I know exactly how to integrate.
- Acceptance Criteria: spec covers accounts, payments, consent endpoints; renders correctly in Swagger UI

**KTO-15 — OAuth2 client credentials flow for TPP access**

- Type: Story | Points: 5 | Labels: `security`, `backend`
- Description: As Alex, I want to authenticate my application via OAuth2 so that I can call the API on behalf of a consented user.
- Acceptance Criteria: token issuance, expiry, and refresh work; invalid credentials return 401

**KTO-16 — Customer consent flow (PSD2-style)**

- Type: Story | Points: 5 | Labels: `security`, `backend`, `frontend`
- Description: As Priya, I want to explicitly approve or deny a third party's request to access my account data so that I stay in control.
- Acceptance Criteria: consent has scope (read-accounts, initiate-payments), an expiry, and can be revoked; revoked consent immediately blocks further access

**KTO-17 — Consent & access audit log**

- Type: Story | Points: 3 | Labels: `compliance`, `backend`
- Description: As Daniel (compliance), I want a full audit trail of consent grants, revocations, and API access so that the platform is auditable.
- Acceptance Criteria: every consent event and every TPP API call is logged with timestamp, actor, and scope; queryable by account

---

### EPIC-5: Fraud & Anomaly Detection

**KTO-18 — Generate synthetic transaction dataset**

- Type: Task | Points: 2 | Labels: `ai`, `data`
- Description: As a developer, I need a synthetic dataset of normal + anomalous transactions so that I can train and evaluate a model without real data.

**KTO-19 — Train anomaly detection model**

- Type: Story | Points: 5 | Labels: `ai`, `ml`
- Description: As the system, I need a model (Isolation Forest or autoencoder) that scores transactions by anomaly likelihood so that suspicious activity can be flagged.
- Acceptance Criteria: model evaluated with precision/recall on a held-out synthetic test set; results documented in the README

**KTO-20 — Real-time scoring service consuming Kafka**

- Type: Story | Points: 5 | Labels: `ai`, `backend`, `kafka`
- Description: As the system, I want every `payment.initiated` event scored in near-real-time so that fraud is caught before completion.
- Acceptance Criteria: consumes the topic, scores within a defined latency budget, publishes `fraud.flagged` for high-risk transactions

**KTO-21 — Fraud review queue (ops console)**

- Type: Story | Points: 3 | Labels: `frontend`, `angular` | Depends on: EPIC-8
- Description: As Mia, I want to see flagged transactions in a queue so that I can approve or reject them.

---

### EPIC-6: AI Banking Assistant

**KTO-22 — Embed transaction/account data for retrieval**

- Type: Task | Points: 3 | Labels: `ai`, `backend`
- Description: As the system, I need transaction descriptions embedded and indexed so that relevant records can be retrieved for a natural-language query.

**KTO-23 — RAG query endpoint**

- Type: Story | Points: 5 | Labels: `ai`, `backend`
- Description: As Priya, I want to ask questions like "how much did I spend on groceries last month" so that I get an answer grounded in my real data.
- Acceptance Criteria: retrieves relevant transactions, passes them as context to the LLM, returns a grounded answer (not hallucinated); handles "no relevant data" gracefully

**KTO-24 — Assistant chat UI**

- Type: Story | Points: 3 | Labels: `frontend`, `react` | Depends on: EPIC-8
- Description: As Priya, I want a chat interface in the dashboard so that I can talk to the assistant naturally.

---

### EPIC-7: Platform & Observability

**KTO-25 — Dockerize all services**

- Type: Task | Points: 3 | Labels: `infra`, `docker`

**KTO-26 — Docker Compose for full local stack**

- Type: Task | Points: 2 | Labels: `infra`, `docker`
- Acceptance Criteria: `docker compose up` brings up every service, Kafka, Postgres, and the schema registry in one command

**KTO-27 — Kubernetes manifests / Helm chart**

- Type: Story | Points: 5 | Labels: `infra`, `kubernetes`
- Acceptance Criteria: each service has readiness/liveness probes, resource limits, and a ConfigMap for environment config

**KTO-28 — Metrics & dashboards**

- Type: Story | Points: 3 | Labels: `infra`, `observability`
- Description: As Sam, I want Prometheus metrics and Grafana dashboards so that I can see system health at a glance.

**KTO-29 — Circuit breakers on inter-service calls**

- Type: Story | Points: 3 | Labels: `backend`, `resilience`
- Description: As the system, I want to fail gracefully when a downstream service is unavailable so that one outage doesn't cascade.
- Acceptance Criteria: demonstrated with a chaos test (kill a dependency, confirm graceful degradation, not a crash)

---

### EPIC-8: Frontend

**KTO-30 — Customer dashboard shell (React)**

- Type: Task | Points: 3 | Labels: `frontend`, `react`

**KTO-31 — Balance & transaction views**

- Type: Story | Points: 3 | Labels: `frontend`, `react`

**KTO-32 — Payment initiation flow**

- Type: Story | Points: 3 | Labels: `frontend`, `react`

**KTO-33 — Ops console shell (Angular)**

- Type: Task | Points: 3 | Labels: `frontend`, `angular`

**KTO-34 — Consent management UI**

- Type: Story | Points: 3 | Labels: `frontend`, `react`

---

## 8. Board execution — how a ticket moves

`Backlog → Ready → In Progress → In Review → Done`

- **Ready** means acceptance criteria are clear enough to start (all tickets above already qualify)
- **In Progress** — you're actively coding; only one or two tickets here at a time, mirroring real WIP limits
- **In Review** — treat this seriously even solo: open a PR against `main`, let CI run, review your own diff before merging as if someone else would read it
- **Done** — merged, and the acceptance criteria are demonstrably met (not just "code written")

## 9. Suggested GitHub Projects setup

- **Board columns:** Backlog → Ready → In Progress → In Review → Done
- **Labels:** by type (`story`, `task`, `bug`), by area (`backend`, `frontend`, `ai`, `infra`, `security`, `compliance`), by language (`java`, `kotlin`, `react`, `angular`)
- **Milestones:** one per epic (EPIC-1 … EPIC-8), gives you a visible "% complete" per epic
- **Issue template:** mirror the ticket format above — Type, Points, Labels, Description (As a / I want / so that), Acceptance Criteria
- **Suggested build order:** EPIC-3 (schemas) → EPIC-1 → EPIC-2 → EPIC-4 → EPIC-7 (enough infra to run everything) → EPIC-5 → EPIC-6 → EPIC-8 (can actually start in parallel once APIs exist)

To stay in scope: only pull a ticket into "In Progress" if it's fully specified above — if you find yourself wanting to build something not on this list, add it as a new ticket in Backlog first rather than expanding the current one.
