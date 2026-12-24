<p align="center"><sub><a href="../../README.md">Krypton</a> › <a href="../README.md">Documentation</a> › Fragment 5b-c</sub></p>

# Fragment 5b-c · Documents and IDs

> Files and identity documents are encrypted in pieces and shown from memory, never from a readable file.

|  |  |
|---|---|
| **What it adds** | Chunked file encryption, image import, a secure zoomable viewer, and ID cards for Aadhaar, PAN, licence, passport, voter ID and others |
| **Written in** | Kotlin (Compose) · Java |
| **Builds on** | Fragments 1 to 4 |
| **Checked by** | `DocCryptoTest`, `DocSecretTest`, `IdRulesTest`, `IdSecretTest` |

## The idea

Files are split into 64 KiB chunks, and each chunk is encrypted and checked on its own. The picker streams into encrypted storage without a temporary copy, and the viewer decodes the image in memory.

```mermaid
flowchart LR
    pick["Picker or scanner"] -->|"stream"| enc["DocCrypto, 64 KiB chunks"]
    enc --> file[("docs/ID.kdoc")]
    file -->|"decrypt chunk by chunk"| bmp["Bitmap in memory"]
    bmp --> view["Secure viewer"]
```

## How it works

1. **Import.** Bytes are encrypted as they stream. The item and its file are created together, and a failure removes both.
2. **Clean-up.** At every unlock, files with no matching item and half-written files are deleted.
3. **View.** Confirm, then the image is decrypted and decoded in memory in a screenshot-proof window with zoom. It closes by itself.
4. **IDs.** You choose the type. The number only *suggests* one: Aadhaar has a Verhoeff checksum and PAN a strict pattern, and both block a wrong number. Licence, passport and voter ID only warn.
5. **One template per type** drives the add form, the preview and the card view.
6. **Photos.** An ID can carry a front and back photo, each bound to its own slot.

## Files

| File | Language | Job |
|---|---|---|
| `crypto/DocCrypto.java` | Java | Chunked encryption and decryption |
| `data/DocFiles.kt` | Kotlin | Writes encrypted files, sweeps leftovers |
| `crypto/IdRules.java` | Java | Number checks, type suggestion, formatting, masking |
| `data/IdTemplates.kt` · `IdSecret.kt` | Kotlin | Fields per type; packed ID |
| `DocumentPage.kt` | Compose | Document page and viewer |
| `IdPage.kt` | Compose | ID card view and photos |

### What chunking protects against

| Attack | Defense |
|---|---|
| Swapping or repeating chunks | A chunk's position is part of its nonce |
| Cutting off the end | The last chunk carries a flag, so an early end fails |
| Moving a file to another item | The header and item ID are tamper-checked |

## Security notes

> [!IMPORTANT]
> - Files are limited to 100 MB, and images are downscaled to fit memory.
> - Each side of an ID photo has its own binding value, so front and back can't be swapped.

## Limits

> [!WARNING]
> - Images only. PDFs need a readable file, which the app refuses to write.
> - Pixels in memory can be released but not wiped.
> - No thumbnails and no export or share button, on purpose.

## Try it

```bash
./gradlew testDebugUnitTest
```

## Check yourself

1. Why does the last chunk carry a flag?
2. Why do front and back photos use different binding values?
3. Why does the app only *suggest* an ID type?

---

<p align="center">[← Cards](../fragment-5a/README.md) &nbsp;·&nbsp; [Scanner →](../fragment-6/README.md)</p>
