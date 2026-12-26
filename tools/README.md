# Tools

## heapcheck.py

Counts how often marker strings appear in the app's Java heap. It needs a debug build, `adb` and Python 3.

```bash
python3 tools/heapcheck.py MARKER [MARKER ...]
python3 tools/heapcheck.py --keep MARKER      # keeps the dump so you can open it in Android Studio
```

> [!CAUTION]
> The dump contains every secret that was in memory. The script deletes it afterwards, and `*.hprof` is ignored by Git. Never share a dump.

Use unique markers, such as `MKRpw9f3a2c1`, so a hit can only come from your test data.

| Result | Meaning |
|---|---|
| `none found` | Nothing searched for is still reachable after a collection |
| found after revealing | Something holds a copy. Re-run with `--keep` and read the *References* tab in Android Studio |
| found before revealing | Something loaded a secret early. That would be a real bug |
