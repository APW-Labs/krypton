<p align="center"><img src="docs/assets/banner.svg" alt="Krypton, a private vault for Android" width="100%"></p>

<p align="center">
  <img alt="Android 7+" src="https://img.shields.io/badge/Android-7%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Java" src="https://img.shields.io/badge/Java-crypto-ED8B00?logo=openjdk&logoColor=white">
  <img alt="C++" src="https://img.shields.io/badge/C%2B%2B-libsodium-00599C?logo=cplusplus&logoColor=white">
  <img alt="No internet permission" src="https://img.shields.io/badge/internet-no%20permission-success">
  <img alt="Material 3 Expressive" src="https://img.shields.io/badge/Material%203-Expressive-6750A4">
</p>

<p align="center"><b>Passwords, cards, IDs, links and scanned documents, encrypted on your phone and decrypted only when you open them.</b></p>

---

## Why Krypton

Most vault apps decrypt everything when you unlock. Krypton doesn't. Titles are searchable, but every secret stays encrypted until the moment you open *that one item* and confirm it's you. When you leave, the key is wiped.

## Features

| | |
|---|---|
| **Passwords** | Generator, masked reveal with a countdown, timed clipboard clearing |
| **Cards** | Brand artwork for Visa, Mastercard, RuPay, Amex and Discover; number checks; security code is opt-in |
| **IDs** | Aadhaar, PAN, licence, passport and voter ID with checksums and card-style views |
| **Links** | Address safety rules, domain confirmation, private browser tabs |
| **Documents** | Chunked file encryption and a screenshot-proof viewer |
| **Scanner** | Automatic corner detection, adjustable corners, three looks, saved straight into the vault |
| **Autofill** | Fills and saves logins in other apps. Every fill asks you to unlock again |
| **Navigation** | Home, Vault, Security and Settings tabs; favourites; wallpaper colours optional |
| **Activity log** | A tamper-evident record of what was viewed, copied or changed |
| **Protection** | Locks when you leave, hides everything from screenshots and recents, no internet permission |

## Screenshots

<p align="center">
  <img src="assets/screenshot_4.png" width="30%" alt="Vault Secure Dashboard" />
  <img src="assets/screenshot_6.png" width="30%" alt="Bento Category Grid" />
</p>

<p align="center">
  <a href="docs/screenshots.md"><b>View full screenshots gallery (17 screens) →</b></a>
</p>

## How it works

```mermaid
flowchart LR
    pw["Master password"] -->|"Argon2id"| kek["Key-encryption key"]
    kek --> vmk(["Master key"])
    fp["Fingerprint"] --> vmk
    vmk -->|"derive"| keys["Per-category keys"]
    keys -->|"wrap"| item["One key per item"]
    item --> data[("Encrypted data")]
```

One master key, locked by your password and by the phone's secure hardware. Everything else is derived from it, and each item gets its own key. [Read the full architecture](docs/architecture.md).

## Tech stack

| Layer | Used for |
|---|---|
| Kotlin, Jetpack Compose, Material 3 Expressive | Screens and theme |
| Java | Encryption, key wrapping and input rules |
| C++ and libsodium | Argon2id and the guarded master key |
| SQLCipher | Encrypted search index |
| CameraX and OpenCV | Scanning |

## Getting started

```bash
git clone https://github.com/apwlabs/krypton
cd Krypton
./gradlew installDebug
```

You need Android Studio and the NDK. CMake builds libsodium on the first sync.

## Tests

```bash
./gradlew testDebugUnitTest            # logic and crypto, no device needed
./gradlew connectedDebugAndroidTest    # native code and memory checks, needs a device or emulator
```

> [!WARNING]
> `VaultKeysTest` creates a vault. Run it on a clean install, not on a phone holding real data.

## Project layout

```text
app/src/main
├── cpp/                      libsodium bridge
└── java/org/apwlabs/krypton
    ├── crypto/               encryption, key wrapping, rules
    ├── data/                 encrypted index, files, activity log
    ├── scan/                 camera and corner detection
    ├── ui/                   theme, card artwork, splash
    └── *.kt                  screens and view-model
docs/                         architecture, security model, one page per fragment
tools/                        memory check scripts
```

## Documentation

| | |
|---|---|
| [Screenshots](docs/screenshots.md) | Full app UI and screen gallery |
| [Architecture](docs/architecture.md) | Layers, key hierarchy, screens |
| [Security model](docs/security-model.md) | What is and isn't protected |
| [Glossary](docs/glossary.md) | Every term in plain language |
| [Fragments](docs/README.md) | One page per piece of the app |

## Security

Krypton is honest about its limits: a rooted phone, a keylogger or a forgotten password are out of reach. Read the [security model](docs/security-model.md), and report problems privately as described in [SECURITY.md](SECURITY.md).

## Roadmap

- [x] Vault, dashboard, passwords, links, cards, IDs, documents, scanner, activity log
- [x] Master key in guarded native memory
- [x] Strings moved to `strings.xml` for translation
- [x] Direct Share integration and Quick Save links
- [ ] Continuous integration
- [ ] Accessibility pass
- [ ] Release signing and shrinking
- [ ] Per-phone Argon2 tuning
- [ ] Master-key rotation
- [ ] Editing items and encrypted backup

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) and the [changelog](CHANGELOG.md).

## Special Thanks

Special thanks to **[Team RisingOS](https://github.com/RisingOS-Revived)** for their official collaboration, refined design inspiration, and partnership in making Krypton beautiful and polished.

## Built with

[libsodium](https://libsodium.org), [SQLCipher](https://www.zetetic.net/sqlcipher/), [OpenCV](https://opencv.org), [CameraX](https://developer.android.com/media/camera/camerax) [Material Design 3](https://m3.material.io), and the fingerprint icon from [Lucide](https://lucide.dev) (ISC license).

## License

Add a license file before publishing.
