# Contributing

## Setup

1. Install Android Studio and the NDK.
2. Open the project and let Gradle sync.
3. Run `./gradlew testDebugUnitTest` before you push.

## Rules for security-sensitive code

> [!IMPORTANT]
> - Never log, print or store a secret, a derived key or decrypted data.
> - Never write a readable copy of a secret to disk, including caches and temporary files.
> - Wipe byte arrays you own as soon as you are done with them.
> - Never reorder `Kind` entries or reuse an `AuditEvent` code. They are saved.
> - New crypto code needs a test that fails when the code is wrong, including a tamper case.

## Commits

Use [Conventional Commits](https://www.conventionalcommits.org/) with one logical change per commit.

```text
feat(cards): show brand artwork on the card page
fix(crypto): read the full 16-byte salt when unlocking
docs: explain fragment 6
test(memory): check the master key leaves no native copy
```

## Pull requests

Describe what changed and how you checked it. Include screenshots for UI changes, in light, dark and pure-black themes.
