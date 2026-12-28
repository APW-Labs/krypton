# Security model

> [!NOTE]
> This page says plainly what Krypton protects and what it can't. Where something can't be protected, it is listed.

## What the app protects against

| Threat | Protection |
|---|---|
| A lost or stolen phone | Everything is encrypted. The master key is wrapped by your password (Argon2id, 64 MiB) and by a key kept in the phone's secure hardware |
| Someone using your unlocked phone | Revealing or copying asks you to confirm again. The vault locks when you leave or after a timeout |
| Looking over your shoulder | Secrets are masked and hide themselves after a short time |
| Screenshots and the recent-apps view | Every window is secure, including dialogs and the camera |
| Other apps and backups | Backups are off, the app has no internet permission, and the clipboard entry is sensitive and cleared on a timer |
| A copied or restored database | Each item has its own key. The activity log is chained, and an older copy shows up |

## What it can't protect against

> [!WARNING]
> - A phone that is rooted, or has malware able to read another app's memory while the vault is open
> - A keylogger or screen reader that is allowed to watch what you type
> - A forgotten master password, which can't be recovered
> - Someone who knows your master password and has the phone

## Autofill

| Threat | Protection |
|---|---|
| A phishing site or app asking for a login | Only the domain the browser reports is used, matched on label boundaries. `evil-example.com` never matches `example.com`, and plain `http` is never filled |
| Someone using your unlocked phone to fill logins | Every fill asks you to unlock again, and the vault locks straight after |
| A password captured when saving | It is sealed with the phone's hardware key, lasts at most ten minutes, and needs your unlock and confirmation to enter the vault |

> [!NOTE]
> An autofill service can see the structure of screens where it is turned on. That is how autofill works. Krypton's service reads only field types and addresses, and stores nothing except a password you have just submitted and may choose to save.

## Where secrets live

| Secret | On disk | In memory |
|---|---|---|
| Master key | Wrapped twice, never plain | Guarded native memory while unlocked. It passes through Java briefly at unlock and when turning on the fingerprint |
| Item contents | Encrypted, one key per item | Decrypted for one screen, then released. Shown text can't be wiped |
| Scans | Encrypted files only | In memory while scanning, never written readable |
| Activity | Encrypted and chained | Read a page at a time |

## Checking it

`tools/heapcheck.py` and the memory tests in `app/src/androidTest` look for leftovers. A passing result means *none found*, not *none exist*.
