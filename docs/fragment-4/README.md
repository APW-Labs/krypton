<p align="center"><sub><a href="../../README.md">Krypton</a> › <a href="../README.md">Documentation</a> › Fragment 4</sub></p>

# Fragment 4 · Passwords

> Passwords stay masked until you ask, and copying one leaves nothing behind.

|  |  |
|---|---|
| **What it adds** | Encrypted credentials, a password generator, masked reveal with a countdown, re-authentication and timed clipboard clearing |
| **Written in** | Kotlin (Compose) · Java |
| **Builds on** | Fragments 1 and 2 |
| **Checked by** | `ItemCryptoTest`, `PasswordPolicyTest` |

## The idea

Each secret has its own random **data key**. That key is locked by a key for its category, derived from the master key. The item's type and ID are tamper-checked, so an encrypted password can't be moved onto another item.

```mermaid
flowchart LR
    vmk["Master key"] -->|"derive"| kind["Password key"]
    kind -->|"wraps"| dek["Item data key"]
    dek -->|"encrypts"| blob[("secrets table")]
```

## How it works

1. **Generate.** A full-screen generator with length, character types, look-alike removal and a live strength estimate.
2. **Save.** Username, password, website and notes are packed, encrypted and stored.
3. **View.** The page shows username, website and notes. The password stays masked until **Reveal** or **Copy**.
4. **Confirm.** Revealing or copying asks for your fingerprint or master password. A grace window (default one minute) avoids repeated prompts.
5. **Reveal.** Coloured tiles separate letters, digits and symbols. A countdown ring runs, and the password hides again.
6. **Copy.** The clipboard entry is marked sensitive, and a timer clears it if it is still ours.

## Files

| File | Language | Job |
|---|---|---|
| `crypto/ItemCrypto.java` | Java | Encrypts and decrypts one item |
| `crypto/PasswordGenerator.java` | Java | Random passwords |
| `data/Credentials.kt` | Kotlin | Packs the four fields |
| `GeneratorDialog.kt` · `PasswordUi.kt` | Compose | Generator, tiles, strength |
| `PasswordPage.kt` | Compose | The password page |
| `ReauthHost.kt` | Compose | Fingerprint or password prompt |

### Stored item layout

`version (1) | wrapped data key (60) | IV (12) | encrypted data | tag (16)`

## Security notes

> [!IMPORTANT]
> - The fingerprint check decrypts a stored copy of the master key and compares it with the one in memory. It does not trust a bare "success" message.
> - Five wrong confirmations lock the vault.

## Limits

> [!WARNING]
> - A revealed password becomes a `String`, which can't be wiped. It is shown briefly.
> - The clipboard timer stops if Android ends the app first.
> - Username, website and notes show without a confirmation.
> - Never reorder the `Kind` entries. Their positions are saved and bound into the encryption.

## Try it

```bash
./gradlew testDebugUnitTest
```

## Check yourself

1. Why does each item have its own data key?
2. What stops one password being pasted onto another item?
3. Why compare keys instead of trusting the fingerprint result?

---

<p align="center">[← Private links](../fragment-3/README.md) &nbsp;·&nbsp; [Cards →](../fragment-5a/README.md)</p>
