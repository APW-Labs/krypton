# Security model

## What the app protects against

| Threat | Protection |
|---|---|
| A lost or stolen phone | Everything is encrypted. The master key is wrapped by your password (Argon2id, 64 MiB) and by a key kept in the phone's secure hardware |
| Someone using your unlocked phone | Revealing or copying asks you to confirm again. The vault locks when you leave or after a timeout |
| Looking over your shoulder | Secrets are masked and hide themselves after a short time |
| Screenshots and the recent apps view | Every window is secure |
| Other apps and backups | Backups are off, the app has no internet permission, and the clipboard entry is marked sensitive and cleared on a timer |
| A copied or restored database | Each item has its own key. The activity log is chained, and an older copy shows up |

## What it doesn't protect against

- A phone that is rooted, or has malware that can read another app's memory while the vault is open
- A keylogger or screen reader that is allowed to watch what you type
- A forgotten master password, which can't be recovered
- Someone who knows your master password and has the phone

## Where secrets live

| Secret | On disk | In memory |
|---|---|---|
| Master key | Wrapped twice, never plain | Protected native memory while unlocked. It passes through Java briefly at unlock and when turning on biometrics |
| Item contents | Encrypted, one key per item | Decrypted for one screen, then released. Shown text can't be wiped |
| Scans | Encrypted files only | In memory while scanning, never written readable |
| Activity | Encrypted, chained | Read a page at a time |

## Checking it

`tools/heapcheck.py` and the memory tests in `app/src/androidTest` look for leftovers.