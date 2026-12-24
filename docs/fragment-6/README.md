<p align="center"><sub><a href="../../README.md">Krypton</a> › <a href="../README.md">Documentation</a> › Fragment 6</sub></p>

# Fragment 6 · Scanner

> A scan never exists as a readable file: camera, corners, straightening and encryption all happen in memory.

|  |  |
|---|---|
| **What it adds** | Automatic corner detection, steady-hold capture, adjustable corners, three looks, and saving straight to IDs or documents |
| **Written in** | Kotlin (Compose) · OpenCV · CameraX |
| **Builds on** | Fragments 5a to 5c |
| **Checked by** | `QuadTest`, `QuadMoveTest`, `FrameTest`, plus real-phone checks |

## The idea

The camera hands over frames and the photo as bytes. The app finds the document's corners, straightens it, cleans it up, and encrypts the result. Nothing is written readable, and nothing reaches the gallery.

```mermaid
flowchart LR
    cam["Camera frames"] --> find["Find corners"]
    find --> steady{"Held steady?"}
    steady -->|"yes"| shot["Photo as bytes"]
    shot --> adj["Adjust corners"]
    adj --> fix["Straighten and clean up"]
    fix --> save["Encrypt and save"]
```

## How it works

1. **Detect.** Each preview frame is blurred, edges are found with automatic thresholds, and the largest four-cornered shape wins.
2. **Check.** Shapes that are too small, thin, twisted or badly angled are rejected.
3. **Hold steady.** The outline smooths itself and capture fires after eight steady frames, or tap the shutter.
4. **Adjust.** The whole photo appears with four draggable corners.
5. **Straighten.** A perspective transform flattens the page, sized from the longer sides.
6. **Looks.** Original, Enhanced (even light, sharper) or Black and white (good for paper).
7. **Save.** Into an ID side or a new document, encrypted as it leaves.

## Files

| File | Language | Job |
|---|---|---|
| `scan/Quad.kt` | Kotlin | Corner geometry, plausibility, steadiness tracker |
| `scan/Frame.kt` | Kotlin | Turns corners upright |
| `scan/DocumentDetector.kt` | Kotlin · OpenCV | Finds the document in each frame |
| `scan/Straighten.kt` | Kotlin · OpenCV | Perspective correction and looks |
| `scan/ScanDialog.kt` | Compose | Secure camera window, overlay, adjust, review |

## Security notes

> [!IMPORTANT]
> - The window is secure, so the live preview can't be screenshotted.
> - Original photo bytes are wiped when you leave the adjust screen.
> - Camera permission is asked only when you first scan, and denial is handled.

## Limits

> [!WARNING]
> - Detection works best on a plain, dark surface. Busy backgrounds and white-on-white are hard.
> - OpenCV adds about 25 MB per CPU type.
> - Bitmaps in memory can be released but not wiped.
> - The preview and photo can differ slightly in field of view on some phones. Adjust fixes it.

## Try it

```bash
./gradlew testDebugUnitTest
adb shell run-as org.apwlabs.krypton find . -iname '*.jpg' -o -iname '*.png'   # expect nothing
```

## Check yourself

1. Why wait for steady corners before capturing?
2. Why measure the output from the longer sides?
3. What would leave a readable copy of a scan, and how is it avoided?

---

<p align="center">[← Documents and IDs](../fragment-5bc/README.md) &nbsp;·&nbsp; [Activity log →](../fragment-7/README.md)</p>
