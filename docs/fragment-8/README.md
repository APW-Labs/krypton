<p align="center"><sub><a href="../../README.md">Krypton</a> › <a href="../README.md">Documentation</a> › Fragment 8</sub></p>

# Fragment 8 · Crypto module and memory hardening

> The master key lives in guarded native memory, and everything else is derived from it on demand.

|  |  |
|---|---|
| **What it adds** | `SecureKey` in C++, per-category key derivation, memory tests and a Java heap check |
| **Written in** | C++ (libsodium) · Java · Kotlin · Python |
| **Builds on** | All earlier fragments |
| **Checked by** | `SecureKeyTest`, memory tests (device), `tools/heapcheck.py` |

## The idea

While the vault is open, the master key sits in memory allocated by libsodium: guarded on both sides, locked in RAM, no-access between uses, and zeroed when freed. Java never keeps a copy; it asks native code to *derive* the keys it needs and wipes them after one operation.

```mermaid
flowchart LR
    unwrap["Unlock: Java unwraps the key"] --> sk["SecureKey, native and guarded"]
    unwrap -. "Java copy wiped" .-> x(("gone"))
    sk -->|"derive: kind"| ck["Category key, one operation"]
    sk -->|"derive: index"| dk["Database key"]
    sk -->|"derive: audit"| lk["Log key"]
```

## How it works

1. **Hold.** `SecureKey.from()` copies the key into protected memory and the caller wipes its own copy.
2. **Derive.** HMAC-SHA256 with a label (such as `krypton/kind/1`) gives unrelated keys. The results are byte-identical to the earlier Java derivation, so no data needed converting.
3. **Use and wipe.** Category keys exist in Java for one operation.
4. **Close safely.** One lock covers use and closing, so closing on one thread can't touch freed memory on another.
5. **Check.** Native tests scan the app's own memory for a marker, and a script counts markers in the Java heap.

## Files

| File | Language | Job |
|---|---|---|
| `cpp/securekey.cpp` | C++ | Guarded key holder: derive, compare, export, destroy |
| `crypto/SecureKeyNative.java` | Java | The bridge |
| `crypto/SecureKey.kt` | Kotlin | The safe wrapper |
| `crypto/ItemCrypto.java` | Java | Takes a category key, not the master key |
| `tools/heapcheck.py` | Python | Counts markers in a heap dump |

### What the protection gives you

- **Guard pages** around the key, so an overrun crashes instead of leaking
- **Locked in RAM**, so it isn't written to swap
- **No access between uses**, so a stray read faults
- **Zeroed when freed**

## Security notes

> [!IMPORTANT]
> - `export()` exists for exactly one job: wrapping the key for the fingerprint.
> - libsodium is pinned to an exact commit, so builds can't silently change the crypto code.

## Limits

> [!WARNING]
> - The key passes through Java twice, at unlock and when turning on the fingerprint. Both copies are wiped straight away, but the garbage collector may have moved them first.
> - Revealed text becomes a `String`, which can't be wiped.
> - A passing memory check means *none found*, not *none exist*. It can't see the keyboard app, the clipboard service or a rooted phone.
> - Hashing cost isn't tuned per phone yet.

## Try it

```bash
./gradlew connectedDebugAndroidTest
python3 tools/heapcheck.py MKRpw9f3a2c1 4242424242424242
```

## Check yourself

1. Why derive a key per category instead of using the master key everywhere?
2. Why does the wrapper use one lock for both use and closing?
3. Why doesn't a passing memory check prove there are no copies?

---

<p align="center">[← Activity log](../fragment-7/README.md) &nbsp;·&nbsp; [Autofill →](../fragment-9/README.md)</p>
