# ADR 0002 - Crypto core and storage (Milestones 3-4)

- **KDF:** Argon2id via `argon2kt` 1.5.0 (wrapper of the reference C implementation, ABIs incl. 32/64-bit ARM and x86).
  It is behind the `PasswordKdf` interface so the library can be swapped. Verify the `Argon2Kt().hash(...)` signature on version bumps.
  Defaults 64 MiB / t=3 / p=1 are PROVISIONAL: calibrate on low/mid/high devices before release (Milestone 10).
  Stored params are bounds-checked (8-256 MiB, t<=10, p<=4) before any derivation.
- **Hierarchy:** random 256-bit DEK encrypts the payload (AES-256-GCM, random 96-bit nonce per encryption);
  KEK = Argon2id(NFC-UTF8 password, 16-byte random salt) wraps the DEK. The wrap's AAD is the full metadata header, so
  tampering with salt/params/ids fails authentication. Payload AAD = magic + version + vaultId.
- **Password Unicode policy (ADR 11):** NFC normalization + UTF-8, no trimming or case folding, identical at create and unlock.
- **Storage (ADR 3):** no Room/SQLCipher. Two files in `filesDir/vault/`: `metadata.vxm` (non-secret KDF params, salt, wrapped DEK)
  and `data.vxv` (one encrypted JSON payload incl. profile). Search runs in memory; no plaintext index exists on disk.
  Writes: temp file + fsync + atomic rename. Creation writes data first, metadata last, then re-reads and verifies;
  `metadata exists` == `vault complete`. Interrupted setup (data without metadata) is detected as INCOMPLETE and cleaned at next creation.
- **Profile name** lives inside the encrypted payload, so it is only shown after unlock (no plaintext PII on disk).
- **Session:** DEK + payload exist only between unlock and lock; never persisted. `onStop` locks (default "lock when leaving app").
  Lock zeroes the DEK under the same monitor used for encryption, so a write cannot use a zeroed key.
- **Known limits:** JVM Strings holding secrets cannot be wiped (documented, spec 11.3); `FLAG_SECURE` is app-wide for now.
