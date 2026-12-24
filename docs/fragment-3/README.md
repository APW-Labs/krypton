<p align="center"><sub><a href="../../README.md">Krypton</a> › <a href="../README.md">Documentation</a> › Fragment 3</sub></p>

# Fragment 3 · Private links

> Links stay hidden until you ask, and they're checked every time they are saved or opened.

|  |  |
|---|---|
| **What it adds** | Encrypted links, address safety rules, domain confirmation and private browser tabs |
| **Written in** | Kotlin (Compose) · Java |
| **Builds on** | Fragments 1 and 2 |
| **Checked by** | `UrlGuardTest`, `LinkSecretTest` |

## The idea

A saved link is a secret. Its path or query can hold a token that grants access to an account. So a link is encrypted like a password, shown only on request, and checked on the way in and again on the way out.

```mermaid
flowchart LR
    addr["Address"] --> guard["UrlGuard"]
    guard --> pack["LinkSecret"]
    pack --> enc["ItemCrypto, Link key"]
    enc --> db[("secrets")]
```

## How it works

1. **Save.** `UrlGuard` accepts or rejects the address and cleans it.
2. **Show.** The domain is shown with the path hidden as dots until you choose *Show full*. It hides again after a timeout.
3. **Open.** A dialog shows the real domain, with warnings for `http` and look-alike hosts. The address is checked again just before launching.
4. **Browse privately.** On supporting browsers (Chrome 136 or later) the link opens in a private tab, so no history is kept.

## Files

| File | Language | Job |
|---|---|---|
| `crypto/UrlGuard.java` | Java | Accepts, rejects and cleans addresses |
| `data/LinkSecret.kt` | Kotlin | Packs address and notes |
| `LinkPage.kt` | Compose | Link page and open confirmation |
| `VaultViewModel.kt` | Kotlin | `saveLink`, `revealLink` |

### What `UrlGuard` blocks

| Input | Why |
|---|---|
| `javascript:`, `file:`, `intent:`, `data:`, `mailto:` | Can run code or open other apps |
| `https://google.com@evil.com` | The part before `@` is a username; the real site is `evil.com` |
| Spaces and control characters | Used to hide parts of an address |
| Non-Latin letters in the host | Look-alike risk. Use the `xn--` form |

## Security notes

> [!IMPORTANT]
> - `http` is allowed but flagged, and `xn--` hosts are flagged as possible look-alikes.
> - The address is a secret, so copying it uses the timed, sensitive clipboard.

## Limits

> [!WARNING]
> - Private tabs need a supporting browser. Otherwise the link opens normally, after a warning.
> - The address becomes a `String` while shown. The auto-hide timer limits how long.
> - Search covers titles and tags, never addresses.

## Try it

```bash
./gradlew testDebugUnitTest
```

## Check yourself

1. Why is the address checked again when opening?
2. What would `https://google.com@evil.com` do without the username rule?
3. Why does a link blob fail to open as a password?

---

<p align="center">[← Dashboard and Add flow](../fragment-2/README.md) &nbsp;·&nbsp; [Passwords →](../fragment-4/README.md)</p>
