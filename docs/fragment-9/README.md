<p align="center"><sub><a href="../../README.md">Krypton</a> › <a href="../README.md">Documentation</a> › Fragment 9</sub></p>

# Fragment 9 · Autofill

> Fill and save logins in other apps, with the vault unlocked afresh for every fill.

| | |
|:--|:--|
| **What it adds** | An Android autofill service, a strict website and app matcher, and a confirm-before-saving screen |
| **Written in** | Kotlin (Compose) · Java |
| **Builds on** | Fragments 1 to 4 and 7 |
| **Checked by** | `HostMatchTest`, `FormGuessTest`, and checks on a real phone |

## The idea

The autofill service never opens the vault. When a login form appears in another app, it offers one locked suggestion. Tapping it opens a Krypton unlock screen, which finds the saved logins for that exact website or app, fills the fields, and locks the vault again.

```mermaid
sequenceDiagram
    participant App as Other app or browser
    participant OS as Android autofill
    participant Svc as Krypton service
    participant Act as Krypton unlock screen
    App->>OS: A login form appears
    OS->>Svc: Fill request (field structure only)
    Svc-->>OS: One locked suggestion
    OS->>Act: You tap it
    Act->>Act: Unlock, then find logins for this domain
    Act-->>OS: Username and password
    OS-->>App: Fields are filled
    Note over Act: The vault locks again
```

## How it works

1. **Find the form.** The service reads the screen structure and guesses the username and password fields from hints, input types and position.
2. **Offer, don't open.** It answers with a locked suggestion. It never touches the vault, so it works even when everything is locked.
3. **Unlock and match.** After you unlock, the saved logins for that domain are found in the encrypted index. Matching uses a `host` column, so no password is decrypted just to search.
4. **Fill.** One match is filled at once. Several are listed for you to choose. The vault then locks.
5. **Save.** When you sign in somewhere new, Android offers to save. The password is sealed with the phone's hardware key in a short-lived file. A Krypton screen asks you to unlock and confirm before it enters the vault, and the file is deleted either way.

## Files

| File | Language | Job |
|---|---|---|
| `autofill/HostMatch.java` | Java | Cleans addresses and decides which logins may be offered |
| `autofill/FormGuess.kt` | Kotlin | Picks the username and password fields, testable without Android |
| `autofill/FormReader.kt` | Kotlin | Turns the screen structure into a form |
| `autofill/KryptonAutofillService.kt` | Kotlin | Answers fill and save requests |
| `autofill/AutofillAuthActivity.kt` | Compose | Unlock, choose, fill |
| `autofill/AutofillSaveActivity.kt` | Compose | Unlock, confirm, save |
| `autofill/PendingSave.kt` | Kotlin | A password waiting for confirmation, sealed and short-lived |
| `autofill/VaultSessionActivity.kt` | Kotlin | Protections shared by both screens |

### Matching rules

| Saved | Request | Offered? |
|---|---|---|
| `example.com` | `example.com` | Yes |
| `example.com` | `login.example.com` | Yes |
| `example.com` | `evil-example.com` | No |
| `example.com` | `example.com.evil.com` | No |
| `login.example.com` | `example.com` | No |
| `android:com.app` | a website | No, apps only match themselves |

## Security notes

> [!IMPORTANT]
> - Every fill needs a fresh unlock, and the vault locks straight after. There is no "stay unlocked for autofill" mode.
> - Only the domain the browser reports is used. A page that doesn't report one is never guessed, and plain `http` pages are never filled.
> - The service ignores Krypton's own screens, and logs nothing about the fields it sees.
> - A password to be saved lives only in a file sealed with the phone's hardware key, for at most ten minutes.
> - Both autofill screens block screenshots and lock when you leave.

## Limits

> [!WARNING]
> - Two-step logins (email first, password on the next page) aren't filled. A visible password field is required.
> - Matching uses a short built-in list of two-part endings such as `co.uk`, not the full Public Suffix List.
> - Saving always creates a new item, since items can't be edited yet.
> - The suggestion is a dropdown. Keyboard inline suggestions aren't supported.
> - Chrome needs **Autofill using another service** turned on.
> - The `host` column reveals which sites you have logins for to anyone who can open the unlocked vault. It is encrypted at rest.
> - Needs Android 11 or later.

## Try it

```bash
./gradlew testDebugUnitTest
```

Then on a phone: Settings → Autofill → Autofill service, open a login page in Chrome, and tap the username field.

## Check yourself

1. Why does the service answer with a locked suggestion instead of the logins themselves?
2. Why does matching use a boundary rule instead of "ends with"?
3. Why is the password sealed in a file, and why is the file deleted when the screen is destroyed?

---

<p align="center">[← Crypto module and memory hardening](../fragment-8/README.md) &nbsp;·&nbsp; [Documentation →](../README.md)</p>
