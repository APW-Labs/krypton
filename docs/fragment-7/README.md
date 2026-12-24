<p align="center"><sub><a href="../../README.md">Krypton</a> › <a href="../README.md">Documentation</a> › Fragment 7</sub></p>

# Fragment 7 · Activity log

> See who touched what, and when, in a log that shows if it has been tampered with.

|  |  |
|---|---|
| **What it adds** | A chained, encrypted log of views, copies, link opens, deletions and failed unlocks, with a verdict banner, filters, retention and clearing |
| **Written in** | Kotlin (Compose) · Java |
| **Builds on** | Fragments 1 to 5 |
| **Checked by** | `AuditChainTest`, `AuditEventTest` |

## The idea

The log records the event, the category and the item's ID. It never records a secret, and not even a title; titles are looked up when you view the page. Each entry carries a code computed from its contents and the one before it.

```mermaid
flowchart LR
    e1["Entry 1"] -->|"HMAC"| m1["code 1"]
    m1 --> e2["Entry 2"]
    e2 -->|"HMAC"| m2["code 2"]
    m2 --> e3["Entry 3"]
    e3 -->|"HMAC"| m3["code 3"]
    m3 -.-> anchor[("Anchor file")]
```

## How it works

1. **Record.** Views, copies, link and photo views, adds, deletes, locks, fingerprint changes and failed confirmations are recorded. A repeat within 10 seconds counts once.
2. **Locked-time journal.** A failed unlock can't be written to the database, so it goes to a small journal sealed with the phone's key and moves into the log at the next unlock.
3. **Verify.** Opening the page checks every entry and the anchor, and shows one of three verdicts: verified, an entry that doesn't fit, or an older copy restored.
4. **Browse.** Entries are grouped by day with Security, Access and Changes filters.
5. **Control.** Opening the page asks to confirm, every time. Old entries are pruned by your retention setting. Clearing asks again and is itself recorded.

## Files

| File | Language | Job |
|---|---|---|
| `crypto/AuditChain.java` | Java | Computes and checks the chain |
| `data/AuditEvent.kt` | Kotlin | Events with stable codes and groups |
| `data/AuditLog.kt` | Kotlin | Stores, verifies and prunes |
| `data/DeviceSeal.kt` | Kotlin | Rollback anchor and locked-time journal |
| `ActivityPage.kt` | Compose | Verdict banner, filters, days |

### What the checks catch

| Attack | Caught by |
|---|---|
| Editing an entry | The chain |
| Deleting or reordering in the middle | The chain and the numbering |
| Restoring an older database | The anchor is ahead of it |
| Cutting off the end | The anchor |

## Security notes

> [!IMPORTANT]
> - The journal stops growing at about 40 KB so a flood of wrong passwords can't fill storage.
> - Entries older than the retention setting are removed from the start only, so the chain stays valid.

## Limits

> [!WARNING]
> - Someone who controls the whole phone can rewrite both the database and the anchor. The log is tamper-**evident**, not tamper-proof.
> - The journal is sealed with the phone's key, not your vault key.
> - Only actions made in the app are recorded.
> - A failed write is skipped quietly so it never blocks you from opening your own data.

## Try it

```bash
./gradlew testDebugUnitTest
```

## Check yourself

1. Why can't the chain alone detect cutting off the end?
2. Why does the log store item IDs and not titles?
3. Why is the locked-time journal needed?

---

<p align="center">[← Scanner](../fragment-6/README.md) &nbsp;·&nbsp; [Crypto module and memory hardening →](../fragment-8/README.md)</p>
