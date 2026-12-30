# Changelog

All notable changes are listed here. The format follows [Keep a Changelog](https://keepachangelog.com/).

## [Unreleased]

### Added
- Four-step vault creation with a password length you choose, and a redesigned unlock screen
- Fingerprint or face unlock, retry delays and automatic locking
- Dashboard with a vault card, live lock countdown, category tiles, recent items and search
- Full-screen Add flow with live previews for cards and IDs
- Passwords with a generator, masked reveal, re-authentication and timed clipboard clearing
- Private links with address checks, domain confirmation and private browser tabs
- Cards with brand artwork, and IDs (Aadhaar, PAN, licence, passport, voter ID) with type artwork
- Encrypted documents with a secure zoomable viewer
- Document scanner with automatic corner detection, adjustable corners and three looks
- Activity log that detects tampering and rollback
- Autofill service that fills and saves logins in other apps, with strict domain matching
- Direct Share integration and Quick Save links from external apps
- Extracted user-facing UI strings to `strings.xml` for localization
- Redesigned About page with external link integration and Team RisingOS Material 3 Expressive bottom sheet
- Master key held in guarded native memory
- Memory checks for native and Java memory
- Pure-black dark theme and a dark style option
- App icon with adaptive layers and a monochrome layer for themed icons
- Bottom navigation with Home, Vault, Security and Settings tabs
- Favourites, category pages and a brand colour scheme (wallpaper colours optional)

### Security
- libsodium pinned to an exact commit
- Common-password and pattern checks

## Planned

- Move text into `strings.xml`
- Continuous integration
- Accessibility pass
- Release signing and shrinking
- Per-phone Argon2 tuning
- Master-key rotation
