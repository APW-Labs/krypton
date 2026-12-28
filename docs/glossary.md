# Glossary

| Term | Meaning |
|---|---|
| **AAD** | Data that is not encrypted but is checked for tampering together with the ciphertext. Binding an item's ID here stops it being moved to another item. |
| **AES-GCM** | A widely used encryption mode that also detects any change to the data. |
| **Anchor** | A copy of the newest log entry's number kept in a separate file, so cutting off or rolling back the log is noticed. |
| **Argon2id** | A deliberately slow, memory-hungry way to turn a password into a key, making guessing expensive. |
| **Autofill service** | An Android component that offers to fill login forms in other apps and to save new logins. The user picks one in system settings. |
| **Chunk** | A 64 KiB piece of a file, encrypted and checked on its own. |
| **Data key** | A random key used for one item or file, itself locked by a category key. |
| **Derive** | Make a new key from a key and a label. Different labels give unrelated keys. |
| **Envelope encryption** | Encrypting data with one key, then locking that key with another. |
| **Guard page** | An unreadable page of memory placed next to a secret, so overruns crash instead of leaking. |
| **HMAC** | A code that proves data wasn't changed, made with a secret key. |
| **IV (nonce)** | A number used once per encryption, so the same data never encrypts the same way twice. |
| **JNI** | The bridge that lets Java and Kotlin call C++. |
| **KEK** | Key-encryption key: the key made from your password that locks the master key. |
| **Keystore** | Android's secure storage for keys that can't be taken out of the phone's hardware. |
| **Luhn** | The checksum used in card numbers. It catches typing mistakes. |
| **Master key (VMK)** | The one random key that everything else is derived from. |
| **Salt** | Random bytes mixed into password hashing so equal passwords give different keys. Not secret. |
| **SQLCipher** | SQLite with the whole database file encrypted. |
| **Tamper-evident** | Changes can be noticed. It does not mean they can be prevented. |
| **Verhoeff** | A checksum that catches every single-digit mistake and every swap of neighbouring digits. Aadhaar numbers use it. |
