# Konto

An event-driven Open Banking / core-banking platform, built to demonstrate the engineering patterns used by European banks (ING, ABN AMRO, Rabobank, NN Group, Deutsche Bank, BNP Paribas): event-driven microservices, PSD2-style Open Banking APIs, polyglot backend services, cloud-native deployment, and applied AI (fraud detection + a RAG-based banking assistant).

---

## Why this README documents two architectures

While designing Konto, we stress-tested every service boundary against one rule:

> **Split into separate services only when (a) one going down should not affect the other, or (b) the two can be eventually consistent. Otherwise, keep them together.**

Applying that rule honestly produces a **leaner architecture than a typical microservices tutorial would show** — because a portfolio project also wants to demonstrate breadth (Kafka, polyglot services, sagas, Kubernetes) that a real lean team wouldn't necessarily build on day one. Rather than quietly picking one and hiding the tension, both versions are documented below, with the reasoning for each split made explicit. This transparency is itself meant to signal engineering judgment to anyone reviewing the project.

**What we actually built lives in the "Skill Demonstration Architecture."** The "Real-World Architecture" is the leaner design we'd choose if this were a production system with a small team and no portfolio motive — it's documented as a comparison, not built separately.

---

## Real-World Architecture (what we'd actually ship in production)

**Guiding idea:** anything that must be transactionally correct together lives in one service, one database. Anything that can tolerate being a little behind, or whose failure shouldn't block money movement, is split out.

```mermaid
flowchart TD
  CA["Customer App<br/>React"] --> GW
  OC["Ops Console<br/>Angular"] --> GW
  GW["Open Banking Gateway<br/>Kotlin + coroutines<br/>(stateless, horizontally scaled)"]
  GW --> CB["Core Banking Service<br/>Java + Spring WebFlux<br/>Payments + Ledger, one DB, one transaction"]
  GW --> CC["Consent & Compliance Service<br/>segregated for audit/regulatory reasons"]
  CB -->|"payment.completed"| K["Kafka event backbone"]
  K --> FD["Fraud Detection<br/>advisory, async scoring"]
  K --> NT["Notifications<br/>near-stateless"]
  K --> AI["AI Assistant<br/>RAG, read-only"]
  CB --> DB1[("Core Banking DB<br/>accounts + ledger + payments")]
  CC --> DB2[("Consent DB")]
```

**Why each boundary exists:**

| Boundary | Reason |
|---|---|
| Core Banking is one service | Payment status and ledger entries must never disagree — no case where committing one without the other is acceptable. Fails the eventually-consistent test, so it isn't split. |
| Gateway is separate | Not a domain service at all — it's stateless edge infrastructure (routing, auth enforcement). Its "failure" is mitigated by running replicas, not by merging it into a domain service. |
| Consent & Compliance is separate | Not a consistency argument — a regulatory one. Auditors want compliance data isolated from the systems that move money (segregation of duties), even though nothing here is technically eventually-inconsistent. |
| Fraud Detection is separate | Deliberately scoped as **advisory, post-hoc** scoring — a payment completes without waiting on it. If it were a hard blocking check (as some real banks do for high-risk transactions), it would need to move inside Core Banking instead. |
| Notifications is separate | A delayed notification is a non-event. Clean pass on both halves of the test. |
| AI Assistant is separate | Read-only, queries a replica. Its downtime never blocks money movement. |

---

## Skill Demonstration Architecture (what's actually implemented in this repo)

**Guiding idea:** split Payments and Ledger back into two services on purpose, to build and demonstrate the distributed-transaction pattern (saga + outbox) that real banks need whenever a domain *can't* fit in one database — even though Konto's own domain didn't strictly require it. Every other boundary is unchanged from the real-world version.

```mermaid
flowchart TD
  CA["Customer App<br/>React"] --> GW
  OC["Ops Console<br/>Angular"] --> GW
  GW["Open Banking Gateway<br/>Kotlin + coroutines"]
  GW --> ACC["Account & Ledger Service<br/>Java + Spring WebFlux"]
  GW --> PAY["Payments Service<br/>Kotlin + coroutines"]
  GW --> CC["Consent & Compliance Service"]
  PAY -->|"payment.initiated"| K["Kafka event backbone<br/>+ schema registry"]
  K -->|"saga: post ledger entries"| ACC
  ACC -->|"ledger.posted / compensate"| K
  K -->|"payment.completed"| PAY
  K --> FD["Fraud Detection<br/>advisory scoring"]
  K --> NT["Notifications<br/>Node.js"]
  K --> AI["AI Assistant<br/>RAG"]
  ACC --> DB1[("Ledger DB")]
  PAY --> DB2[("Payments DB")]
  CC --> DB3[("Consent DB")]
  OBS["Observability<br/>Prometheus + Grafana"] -.-> ACC
  OBS -.-> PAY
  OBS -.-> GW
```

**What this version requires that the real-world version doesn't:**

- **Saga pattern**: Payments Service initiates a payment, emits an event, and only reaches a customer-visible `COMPLETED` state once the Account & Ledger Service confirms the entries were posted. If posting fails, a **compensating action** reverses the Payment to `FAILED` — this is the extra complexity you take on the moment two services must "agree" without a shared transaction.
- **Outbox pattern** in both services, so a DB write and its corresponding Kafka event are never inconsistent with each other.
- Two databases instead of one, with all the operational overhead (two schemas, two migration histories, two places balances/state can theoretically drift if the saga has a bug).

**Honest note for anyone reviewing this repo:** this split is deliberately more distributed than the domain requires. It exists to demonstrate saga/outbox patterns and polyglot service design, which is valuable engineering signal — but a real greenfield team at one of these banks would likely start with the Real-World Architecture above and only split Payments from Ledger if the domain later demanded it (e.g., payments needing independent scaling, or a second team owning that domain).

---

## Core Domain Model

*(See `/docs/domain-model.md` for the full write-up — entities, value objects, invariants, and aggregate boundaries for Account/Ledger, Payment, and Consent.)*

Key invariants enforced regardless of which architecture is running:

- Ledger entries are immutable once created (append-only)
- Every transaction's debit entries sum to exactly its credit entries
- An Account's balance is always derived from its ledger entries, never stored as an independently-editable field
- A Payment moves through a fixed one-directional state machine: `PENDING → PROCESSING → COMPLETED` or `PENDING → PROCESSING → FAILED`

## AI Components

- **Fraud Detection** — consumes the payment event stream, scores each transaction for anomalies (Isolation Forest / autoencoder trained on synthetic data), and raises a `fraud.flagged` event for review. Scoped as advisory, not blocking.
- **AI Assistant** — RAG over embedded transaction/account history, answers natural-language spending questions (e.g. "how much did I spend on groceries last month").

## Tech Stack

| Layer | Technology |
|---|---|
| Core banking / ledger | Java, Spring WebFlux, R2DBC, PostgreSQL |
| Payments (skill-demo split) | Kotlin, coroutines |
| Gateway | Kotlin, coroutines, OAuth2, OpenAPI |
| Event backbone | Kafka, Avro, Schema Registry |
| Notifications | Node.js |
| Frontend | React (customer), Angular (ops console) |
| Infra | Docker, Kubernetes, Helm |
| Observability | Prometheus, Grafana, Resilience4j |

## Project Management

Built agile-style, tracked via GitHub Projects. See `BACKLOG.md` for the full epic/user-story breakdown (ticket prefix `KTO-`).
