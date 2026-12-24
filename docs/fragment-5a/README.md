<p align="center"><sub><a href="../../README.md">Krypton</a> › <a href="../README.md">Documentation</a> › Fragment 5a</sub></p>

# Fragment 5a · Cards

> Cards get their own artwork per brand, and every digit stays hidden until you confirm.

|  |  |
|---|---|
| **What it adds** | Card rules, brand artwork, live preview while adding, masked reveal and an opt-in security code |
| **Written in** | Kotlin (Compose) · Java |
| **Builds on** | Fragments 1, 2 and 4 |
| **Checked by** | `CardRulesTest`, `CardSecretTest` |

## The idea

A card is one encrypted item: number, expiry, holder, optional security code and notes. Only the title and tags go in the searchable index, and the last four digits are not shown in the list.

```mermaid
flowchart LR
    form["Form"] --> rules["CardRules"]
    rules --> pack["CardSecret"]
    pack --> enc["ItemCrypto, Card key"]
    enc --> db[("secrets")]
    db -. "reveal" .-> art["Brand artwork"]
```

## How it works

1. **Add.** Type a number and the preview card changes design as the brand is recognised.
2. **Check.** A checksum (Luhn), brand-specific length and a real expiry are required.
3. **Sealed.** Until revealed, the card shows a neutral locked design with every field as dots.
4. **Reveal.** After confirming, the card fades into its brand design, with the number grouped like the real card.
5. **Security code.** Saved only if you turn on a setting (off by default). A separate action erases codes already saved.

## Files

| File | Language | Job |
|---|---|---|
| `crypto/CardRules.java` | Java | Checksum, brand guess, grouping, masking, expiry |
| `data/CardSecret.kt` | Kotlin | Packs the five fields |
| `ui/CardArt.kt` | Compose | Gradient and doodle artwork per brand |
| `CardPage.kt` | Compose | Card page, reveal, copy |
| `AddPage.kt` | Compose | Card form with live preview |

### Brand looks

| Brand | Look |
|---|---|
| Visa | Blue, sweeping curves |
| Mastercard | Dark, two overlapping circles |
| RuPay | Green with saffron, white and green bands |
| American Express | Blue with concentric rings |
| Discover | Orange with a large arc |
| Other | Purple waves |

The artwork is stylised and uses no official logos. The brand isn't stored in readable form, which is why a card shows its design only after you reveal it.

## Security notes

> [!IMPORTANT]
> - Cards ignore the confirmation grace window by default. Every reveal or copy asks again.
> - `VACUUM` after removing saved codes drops old copies from the database file.

## Limits

> [!WARNING]
> - The number becomes a `String` while shown, so it is shown only briefly.
> - The brand guess can be wrong where ranges overlap, such as RuPay and Discover. It is cosmetic.
> - Flash storage may keep old data after `VACUUM`. Old copies remain encrypted.
> - No editing yet.

## Try it

```bash
./gradlew testDebugUnitTest
```

## Check yourself

1. Why is the brand read before the number is masked?
2. Why does the app discard a typed security code when the setting is off?
3. Why can't a card show its brand design before it is revealed?

---

<p align="center">[← Passwords](../fragment-4/README.md) &nbsp;·&nbsp; [Documents and IDs →](../fragment-5bc/README.md)</p>
