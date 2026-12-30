# Architecture

## Layers

```mermaid
flowchart TB
    subgraph UI["Kotlin and Jetpack Compose"]
        screens["Screens: setup, unlock, dashboard, add, item pages, settings, activity"]
        theme["Material 3 Expressive theme, card artwork"]
    end
    vm["VaultViewModel: session, locking, re-authentication"]
    subgraph Logic["Kotlin and Java"]
        data["data: encrypted index, secrets, files, audit log"]
        crypto["crypto: item and file encryption, rules, key wrapping"]
        scan["scan: camera, corner detection, straightening"]
    end
    subgraph Native["C++ with libsodium"]
        argon["Argon2id password hashing"]
        secure["SecureKey: guarded master key"]
    end
    UI --> vm --> Logic --> Native
```

## Key hierarchy

```mermaid
flowchart TB
    pw["Master password"] -->|"Argon2id"| kek["Key-encryption key"]
    hw["Phone hardware key"]
    fp["Fingerprint-gated key"]
    kek --> vmk(["Master key"])
    hw --> vmk
    fp --> vmk
    vmk -->|"derive: kind 0 to 4"| kinds["Category keys"]
    vmk -->|"derive: index"| idx["Database key"]
    vmk -->|"derive: audit"| log["Log key"]
    kinds -->|"wrap"| dek["One data key per item or file"]
```

Three different things can open the master key (your password, the phone's hardware key together with your password, or your fingerprint). Everything else is derived from it, so there is only one secret to protect in memory.

## Screens

```mermaid
flowchart LR
    splash["Splash"] --> setup["Create vault"]
    splash --> unlock["Unlock"]
    setup --> shell
    unlock --> shell
    subgraph shell["Main screen, bottom navigation"]
        home["Home"]
        vault["Vault"]
        security["Security"]
        settings["Settings"]
    end
    home --> add["Add item"]
    vault --> add
    vault --> cat["Category"]
    home --> item["Password, card, link, ID, document"]
    cat --> item
    security --> activity["Activity log"]
    settings --> about["About"]
    item --> scan["Scanner"]
    add --> scan
```

## Data at rest and in memory

| Data | On disk | In memory while unlocked |
|---|---|---|
| Master key | Wrapped twice, never plain | Guarded native memory |
| Titles, tags, dates | Encrypted database | Text, while the dashboard is open |
| Item contents | Encrypted, one key per item | Decrypted for one screen, then released |
| Documents and photos | Encrypted chunked files | Decoded bitmap while viewing |
| Scans | Never written readable | In memory while scanning |
| Activity | Encrypted and chained | One page at a time |

## Packages

```text
app/src/main
├── cpp/                  libsodium bridge: Argon2id and SecureKey
└── java/org/apwlabs/krypton
    ├── access/           secure spaces, dial receiver, tile service
    ├── autofill/         autofill service, form reader & matcher
    ├── crypto/           key wrapping, item and file encryption, input rules
    ├── data/             encrypted index, secrets, files, activity log, templates
    ├── scan/             camera, corner detection, straightening
    ├── share/            direct share receiver, share queue & shortcuts
    ├── ui/               theme, card artwork, splash
    └── *.kt              screens, VaultViewModel, settings
```
