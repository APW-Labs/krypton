<p align="center"><img src="assets/logo.svg" alt="" width="72"></p>

# Documentation

Everything about how Krypton is built, written so you can understand each piece you are adding. Start with the [architecture](architecture.md), then read the fragments in order.

| Start here | |
|---|---|
| [Architecture](architecture.md) | Layers, key hierarchy, screens and data flow |
| [Security model](security-model.md) | What is protected, from whom, and the limits |
| [Glossary](glossary.md) | Every term used, in plain language |

## The fragments

| # | Fragment | What it covers | Status |
|---|---|---|---|
| 1 | [Setup and unlock](fragment-1/README.md) | A four-step sign-up flow, a redesigned unlock screen, fingerprint unlock, retry delays and automatic locking | Done |
| 2 | [Dashboard and Add flow](fragment-2/README.md) | A vault card with a live lock countdown, category tiles, recent items, search, an empty state and a full-screen Add flow | Done |
| 3 | [Private links](fragment-3/README.md) | Encrypted links, address safety rules, domain confirmation and private browser tabs | Done |
| 4 | [Passwords](fragment-4/README.md) | Encrypted credentials, a password generator, masked reveal with a countdown, re-authentication and timed clipboard clearing | Done |
| 5a | [Cards](fragment-5a/README.md) | Card rules, brand artwork, live preview while adding, masked reveal and an opt-in security code | Done |
| 5b-c | [Documents and IDs](fragment-5bc/README.md) | Chunked file encryption, image import, a secure zoomable viewer, and ID cards for Aadhaar, PAN, licence, passport, voter ID and others | Done |
| 6 | [Scanner](fragment-6/README.md) | Automatic corner detection, steady-hold capture, adjustable corners, three looks, and saving straight to IDs or documents | Done |
| 7 | [Activity log](fragment-7/README.md) | A chained, encrypted log of views, copies, link opens, deletions and failed unlocks, with a verdict banner, filters, retention and clearing | Done |
| 8 | [Crypto module and memory hardening](fragment-8/README.md) | `SecureKey` in C++, per-category key derivation, memory tests and a Java heap check | Done |
| 9 | [Autofill](fragment-9/README.md) | An autofill service that fills and saves logins in other apps, with a fresh unlock for every fill | Done |

## Tools

| Tool | |
|---|---|
| [Memory check tools](../tools/README.md) | Find leftover secrets in Java and native memory |

## How the docs are written

Each fragment follows the same shape: the idea, how it works, the files, security notes, limits, how to try it, and questions to check your understanding. Limits are listed honestly. If something can't be protected, the page says so.
