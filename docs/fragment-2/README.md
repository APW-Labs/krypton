<p align="center"><sub><a href="../../README.md">Krypton</a> › <a href="../README.md">Documentation</a> › Fragment 2</sub></p>

# Fragment 2 · Dashboard and Add flow

> An overview of everything in the vault, with search that never touches a secret.

|  |  |
|---|---|
| **What it adds** | Four tabs (Home, Vault, Security, Settings), a status card with a wavy lock countdown, favourites, category pages, search and a full-screen Add flow |
| **Written in** | Kotlin (Compose) |
| **Builds on** | Fragment 1 |
| **Checked by** | Manual checks on a device |

## The idea

The dashboard works only with **metadata**: the kind, title, tags and dates of each item. These live in an encrypted database. The secrets sit in a separate table and are decrypted only when you open an item.

```mermaid
flowchart LR
    key["Master key (native memory)"] -->|"derive: index"| db[("index.db, SQLCipher")]
    db --> items["items: kind, title, tags, dates"]
    db --> secrets["secrets: encrypted blobs"]
    db --> audit["audit: chained log"]
    items --> ui["Dashboard"]
```

## How it works

1. **Unlock** opens the database with its own key, derived from the master key.
2. **Home.** A status card that checks the vault (log verified, fingerprint, auto-lock) with a wavy countdown to auto-lock, two stat cards, recent items and search.
3. **Vault.** A grid of the five categories with counts, plus All, Favourites and Recent views. Star an item to favourite it.
4. **Security and Settings.** Security shows protection status, suggestions and recent security events; the full activity log asks you to confirm first. Settings groups every option with icons.
5. **Add.** The + button opens a full-screen flow. Choose a category, fill in its own form, and watch cards and IDs preview as you type.
6. **Lock** closes the database and wipes its key.

## Files

| File | Language | Job |
|---|---|---|
| `data/VaultIndex.kt` | Kotlin | Encrypted database: counts, search, add, delete |
| `MainShell.kt` | Compose | Bottom navigation and the four tabs |
| `HomeTab.kt` · `VaultTab.kt` · `SecurityTab.kt` · `SettingsTab.kt` | Compose | One file per tab |
| `CategoryPage.kt` | Compose | Items in one category |
| `Shared.kt` | Compose | Shared rows, badges and headers |
| `AddPage.kt` | Compose | Category picker and a tailored form for each category |
| `ui/theme/CategoryColors.kt` | Kotlin | A colour pair per category, light and dark |
| `VaultViewModel.kt` | Kotlin | Opens and closes the index, idle timer and countdown |

## Security notes

> [!IMPORTANT]
> - Search compares titles and tags only. No secret is decrypted to answer it.
> - Text fields ask keyboards not to learn what you type.
> - The database key has its own label, so one key never does two jobs.

## Limits

> [!WARNING]
> - Titles and tags are ordinary text while unlocked and aren't behind re-authentication. Never put a secret in them.
> - Items can't be edited yet.
> - The filter resets when you come back from another page.

## Try it

```bash
./gradlew assembleDebug
adb exec-out run-as org.apwlabs.krypton head -c 16 no_backup/index.db | xxd   # random bytes, not 'SQLite format 3'
```

## Check yourself

1. Why does the database have its own key?
2. What would break if titles were allowed to hold secrets?
3. Why is the idle timer restarted on every touch?

---

<p align="center">[← Setup and unlock](../fragment-1/README.md) &nbsp;·&nbsp; [Private links →](../fragment-3/README.md)</p>
