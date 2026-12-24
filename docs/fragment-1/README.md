<p align="center"><sub><a href="../../README.md">Krypton</a> › <a href="../README.md">Documentation</a> › Fragment 1</sub></p>

# Fragment 1 · Setup and unlock

> Create a vault, open it with a password or your fingerprint, and lock it again the moment you leave.

|  |  |
|---|---|
| **What it adds** | A four-step sign-up flow, a redesigned unlock screen, fingerprint unlock, retry delays and automatic locking |
| **Written in** | Kotlin (Compose) · Java · C++ |
| **Builds on** | Nothing. Every other fragment builds on this one. |
| **Checked by** | `PasswordPolicyTest` (unit) and `VaultKeysTest` (device, clean install only) |

## The idea

Your password never encrypts your data directly. The app makes a random 32-byte **master key** and locks it in two boxes: one only your password can open, and one only this phone's secure hardware can open.

```mermaid
flowchart LR
    pw["Master password"] -->|"Argon2id + salt"| kek["Key-encryption key"]
    kek -->|"AES-GCM"| inner["Master key, wrapped once"]
    inner -->|"AES-GCM with the phone's hardware key"| hdr[("vault.hdr")]
    fp["Fingerprint-gated key"] -->|"AES-GCM"| bio[("vault.bio")]
```

## How it works

1. **Create.** A random master key and salt are made. Your password is stretched with Argon2id (64 MiB, 3 passes), the key is wrapped under it, wrapped again under the phone's hardware key, and written to `vault.hdr` in one atomic step.
2. **Choose a length.** Setup lets you pick the minimum length, from 8 to 20 characters. Anything under 14 must also look strong, and common or patterned passwords are always refused.
3. **Unlock.** The two layers are removed in reverse order. A wrong password and a damaged header give different messages.
4. **Fingerprint.** A second copy of the master key is wrapped by a hardware key that needs a strong biometric. Adding a new fingerprint to the phone disables it until you unlock with your password.
5. **Slow down guessing.** After 5 wrong passwords the wait starts at 30 seconds and doubles. The count is saved *before* each attempt, so closing the app doesn't reset it.
6. **Lock.** Leaving the app, tapping lock, or the idle timer wipes the key.

## Files

| File | Language | Job |
|---|---|---|
| `crypto/VaultKeys.java` | Java | Wraps and unwraps the master key; reads and writes the files |
| `crypto/Argon2.java` · `cpp/argon2_jni.cpp` | Java · C++ | Password hashing through libsodium |
| `crypto/PasswordPolicy.java` | Java | Length, strength and common-password checks |
| `SetupFlow.kt` | Compose | The four-step creation flow |
| `UnlockScreen.kt` | Compose | Greeting, password field, fingerprint button |
| `VaultViewModel.kt` | Kotlin | State, retry delays, locking |
| `MainActivity.kt` | Kotlin | Window protections, fingerprint prompt, lock on leaving |

### `vault.hdr` (116 bytes)

| Bytes | Content |
|---|---|
| 4 | Magic number (file type) |
| 4 + 4 | Argon2 passes and memory |
| 16 | Salt |
| 12 | IV of the outer layer |
| 76 | Outer ciphertext and tag |

## Security notes

> [!IMPORTANT]
> - The header's settings are tamper-checked and range-checked, so they can't be quietly weakened.
> - The retry delay protects against someone *using the app*. Against someone holding a copy of the files, Argon2id and the phone's hardware key do the work.
> - Every window is secure: screenshots and the recent-apps preview are blank, and other apps can't draw over the screen.

## Limits

> [!WARNING]
> - The master key is in Java memory for a moment at unlock and when turning on the fingerprint (see Fragment 8).
> - A forgotten master password can't be recovered.
> - The password length you choose only applies while you create it. Unlock accepts whatever you set.

## Try it

```bash
./gradlew testDebugUnitTest
./gradlew installDebug
```

## Check yourself

1. Why does the master key exist at all, instead of encrypting data with the password?
2. Why is the failed-attempt count saved before the attempt?
3. What happens to the fingerprint if a new finger is added to the phone?

---

<p align="center">[← Documentation](../README.md) &nbsp;·&nbsp; [Dashboard and Add flow →](../fragment-2/README.md)</p>
