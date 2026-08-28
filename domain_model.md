# Konto — Domain Model

This document is the output of a domain-model-first design pass, done before any table or endpoint was designed. It defines the core entities, value objects, invariants, and aggregate boundaries that everything else (database schema, event schemas, API design) is derived from.

---

## 1. Entities vs. Value Objects

An **entity** has identity that persists over time — two entities with identical data are still different things. A **value object** is defined only by its data — two with the same data are interchangeable.

| Concept | Classification | Why |
| --- | --- | --- |
| Account | Entity | Two accounts with the same balance are still different accounts |
| Customer | Entity | Same reasoning — identity matters, not just attributes |
| Payment | Entity | Two ₹500 payments to the same payee are still distinct events |
| LedgerEntry | Entity | Needs its own identity for audit/history purposes |
| Consent | Entity | A specific grant tied to a specific customer + TPP + scope + expiry |
| Money / Amount | Value object | ₹500 is ₹500 — no identity, fully interchangeable |
| Account identifier (IBAN-style) | Value object | Just a formatted string, no independent lifecycle |
| Scope (e.g. `read-accounts`) | Value object | A label drawn from a fixed set |

---

## 2. Entities and Their Invariants

Invariants are the rules that must **always** hold, regardless of which code path is executing. These are the rules a REST endpoint or an ORM will not enforce on their own unless we design for them explicitly.

### Account

- Balance is never written directly — it is **derived** as the sum of the account's LedgerEntries. Storing balance as an independently-editable field would allow it to silently drift from the ledger truth.
- An Account can only be the source or destination of a transaction while `status = ACTIVE`.

### LedgerEntry

- **Immutable once created.** No update, no delete, ever — enforced at the database level (`REVOKE UPDATE, DELETE` for the application role), not just by convention.
- Entries are always created in balanced pairs sharing a `transactionId`, such that `sum(debit entries) == sum(credit entries)` for that transaction. This is the actual mathematical guarantee behind "double-entry accounting" — without enforcing it, the name is just a label.

### Payment

- State transitions are fixed and one-directional: `PENDING → PROCESSING → COMPLETED` or `PENDING → PROCESSING → FAILED`. No other transition is legal, and none of them run backwards.
- Idempotent on its `idempotencyKey` (enforced via a unique constraint) — replaying the same key never creates a second Payment.
- In the Skill Demonstration architecture, a Payment does not reach a customer-visible `COMPLETED` state until the Account & Ledger Service has confirmed the corresponding ledger entries were posted (see Section 4, Saga).

### Consent

- Has a scope (fixed enum: `read-accounts`, `initiate-payments`, etc.), an expiry, and can be revoked.
- Once revoked, it is revoked permanently — there is no "un-revoke." A new grant must be created instead. This avoids silent re-activation being a security hole.
- Any API access under an expired or revoked Consent must be rejected. The rule belongs to the Consent entity even though enforcement happens at the Gateway.

---

## 3. Aggregates

An aggregate boundary answers one question: **"What must be true at the end of a single transaction, or the data is broken?"** — not "what calls what," and not "what's conceptually related." Two things belong in the same aggregate only if they must be written atomically, in one transaction, every time.

### Account & Ledger aggregate

- **Root:** `Account`
- Owns `LedgerEntry` creation exclusively — no code outside the Account aggregate is allowed to write a LedgerEntry directly. The only entry point is an operation like `account.postTransaction(debitEntry, creditEntry)`, which refuses to execute unless the entries balance.
- This is what actually enforces the double-entry invariant in code, not just in the database schema.

### Payment aggregate

- **Root:** `Payment`, standalone.
- References account IDs but does not own the Account & Ledger aggregate.
- **Why separate, given that only a Payment (mostly) triggers ledger writes:** the test for an aggregate boundary is consistency, not causation. A Payment can move all the way to `FAILED` without ever writing a LedgerEntry (insufficient funds, fraud block, TPP cancellation) — proving the two don't always need to change together. Conversely, ledger corrections (fee reversals, interest postings, manual admin adjustments) touch the ledger with no Payment involved at all. Since the two aggregates don't universally need to commit together, they aren't one aggregate.
- Practically: Payment is owned by the Payments Service (Kotlin); Account & Ledger is owned by the Account & Ledger Service (Java). Two different services, two different databases — which also makes single-transaction atomicity physically impossible between them, reinforcing the same conclusion from the infrastructure side.

### Consent aggregate

- **Root:** `Consent`, standalone.
- References Customer ID and TPP ID but does not own those entities.
- Kept in its own service not because of a consistency requirement, but for **regulatory segregation of duties** — compliance/audit data is intentionally isolated from the systems that move money, so a bug in payments code cannot silently alter consent or audit records.

---

## 4. Cross-Aggregate Consistency: the Payment ↔ Ledger Saga

Because Payment and Account & Ledger are separate aggregates in separate services, completing a payment requires coordinating two transactions that cannot be atomic with each other. This is handled with a **saga**:

1. Payments Service validates the request and idempotency key, creates the Payment in `PENDING`, then `PROCESSING`, and emits a `payment.initiated` event (via the outbox pattern, so the DB write and the event are never inconsistent with each other).
2. Account & Ledger Service consumes the event and attempts to post the balanced ledger entries.
3. **On success:** it emits `ledger.posted`. Payments Service consumes this and marks the Payment `COMPLETED`.
4. **On failure** (e.g. insufficient funds discovered at posting time): it emits `ledger.posting_failed`. Payments Service consumes this as a **compensating action** and marks the Payment `FAILED` — never leaving it stuck in `PROCESSING`.

This saga is the concrete mechanism that makes the Skill-Demonstration architecture's service split safe despite the two aggregates never sharing a transaction. See `README.md` for the full comparison against the leaner Real-World architecture, where this entire saga wouldn't exist because Payment and Ledger would be one service, one transaction.

---

## 5. From Model to Schema

Each aggregate maps directly onto implementation:

- **Table design**: one table per entity, invariants translated into `CHECK` constraints, foreign keys, unique constraints (e.g. `idempotencyKey`), and privilege restrictions (e.g. no `UPDATE`/`DELETE` grants on `ledger_entry`).
- **Event schemas**: `payment.initiated`, `ledger.posted`, `ledger.posting_failed`, `payment.completed` are the saga's event contracts, and must be versioned in the schema registry from the first version onward.
- **Service boundaries**: each aggregate root's owning service is the only writer of that aggregate's tables — no service reaches into another's database directly.
