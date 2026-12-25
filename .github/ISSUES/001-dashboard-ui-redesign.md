# Issue: [UI/UX] Modernize DashboardScreen UI to adhere to Material Design 3 & AOSP Expressive Standards

**Type:** `feature` / `ui-redesign`  
**Target File:** [`app/src/main/java/org/apwlabs/krypton/DashboardScreen.kt`](../../app/src/main/java/org/apwlabs/krypton/DashboardScreen.kt)  
**Status:** Open for Community PRs  

---

## 📌 Problem Statement

The current implementation of [`DashboardScreen.kt`](../../app/src/main/java/org/apwlabs/krypton/DashboardScreen.kt) serves functional requirements for vault navigation, but its visual hierarchy, component density, and layout alignment do not fully comply with modern **Android Open Source Project (AOSP) / Material Design 3 (Material You & Expressive UI)** guidelines.

Specific UI polish & architectural alignment issues identified:
1. **Header & Top Bar Alignment**: The collapsing behavior between `LargeTopAppBar` and the inline `SearchField` creates nested scroll jumps on high-DPI displays.
2. **Component Elevation & Surface Tonal Palette**: Category tiles and `VaultCard` rely on static surface container tokens instead of adaptive M3 expressive color schemes (`surfaceContainerLow`, `surfaceContainerHighest`).
3. **Empty State Proportion**: When no items exist, the layout distribution across variable screen aspect ratios (standard phones, foldables, tablets) leaves uneven vertical whitespace.
4. **Motion & Transitions**: Lacks standard M3 shared-axis layout transitions when filtering categories or toggling item visibility (`showAll`).

---

## 🎯 Proposed Solution & Acceptance Criteria

We are seeking a community PR to refactor [`DashboardScreen.kt`](../../app/src/main/java/org/apwlabs/krypton/DashboardScreen.kt) to match production-grade AOSP Expressive UI standards.

### Key Requirements

#### 1. Search Bar & Header Integration
- Migrate standalone `SearchField` to standard Material 3 `SearchBar` / `DockedSearchBar` or integrate directly into the collapsing top bar.
- Ensure proper IME inset handling (`imePadding()`) when focusing search input.

#### 2. Hero Vault Status Card (`VaultCard`)
- Refactor background shape overlays to use Compose `drawBehind` or explicit clipping layers to guarantee predictable card heights across density scaling (font size / display zoom).
- Apply `MaterialExpressiveTheme` dynamic typography for status indicators (`Auto-lock`, `Fingerprint`, `Screenshots`).

#### 3. Category Tiles & Grid Layout
- Replace hardcoded row wrapping with a adaptive `LazyVerticalGrid` or Compose `FlowRow` for seamless responsiveness on foldables and tablets.
- Integrate smooth ripple feedback and M3 expressiveness (`MaterialShapes.Cookie12Sided` for selected state badges).

#### 4. Motion & Accessibility
- Add smooth layout animations (`animateItem()`, `AnimatedContent`) when filtering items by `Kind`.
- Ensure all clickable surfaces meet Google Play accessibility standards (minimum `48dp` touch target height and valid `contentDescription` strings).

---

## 🛠 Contribution Guidelines

1. Fork the repo and create a feature branch: `git checkout -b feature/dashboard-ui-redesign`.
2. Follow the project's [CONTRIBUTING.md](../../CONTRIBUTING.md) rules and Conventional Commit standards (`feat(ui): update dashboard layout to M3 standards`).
3. Verify changes in both Light, Dark, and Pure-Black themes (`DARK_PURE`).
4. Run `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` prior to opening your Pull Request.
5. Attach screenshots or screen recordings showing Light & Dark theme behavior in the PR description.
