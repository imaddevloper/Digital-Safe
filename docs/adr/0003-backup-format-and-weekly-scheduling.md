# ADR 0003 - Portable Backup Format, Weekly Scheduling, and SAF Storage (Appendix D items 7, 8, 9, 10)

## Context
VaultX requires independently encrypted portable backups that work across devices without cloud accounts, weekly deferrable automatic backups via WorkManager without storing the Master Password or Backup Password, and Storage Access Framework (SAF) folder organization under `VaultX/Backups/{Automatic,Manual}`.

## Options Considered
1. **Store Backup Password in Keystore/EncryptedSharedPreferences for WorkManager** — Rejected: if the device is compromised or extracted while locked, stored credentials undermine backup password independence.
2. **Only run weekly backup if the app happens to be unlocked** — Partial: reliable scheduling is unlikely if the user locks immediately on leaving.
3. **Hybrid v1/v2 `VLTX` Container with EC P-256 Sealed Weekly Snapshots (Chosen)** — Manual backups use `VLTX` v1 (`Argon2id(BackupPassword, salt)` -> `AES-256-GCM`). For weekly backups, enabling the schedule generates an EC P-256 keypair (`AutoBackupKeyBundle`): the public key stays on disk while the private key is encrypted under `Argon2id(BackupPassword, salt)`. Whenever the vault is unlocked and saved/opened, `VaultService` seals a `VLTX` v2 snapshot using an ephemeral ECDH keypair and the public key. `WeeklyBackupWorker` copies and verifies that sealed snapshot to SAF while locked, without ever touching the Master Password or Backup Password.

## Decision
- **Binary format (`VLTX` v1 & v2):** Big-endian, fixed magic `"VLTX"`, explicit version byte, KDF/cipher identifiers, bounded KDF parameters (`8..256 MiB`, `t <= 10`, `p <= 4`) validated before any KDF work, header authenticated via AES-GCM AAD, max file cap `32 MiB`.
- **Weekly scheduling:** `WorkManager` `PeriodicWorkRequest` (`7 days`, unique work `"vaultx_weekly_backup"`, constraints: battery-not-low & storage-not-low). Honest UI explains Android scheduling limits, force-stop impact, and never shows fake completion times.
- **SAF folder layout:** `ACTION_OPEN_DOCUMENT_TREE` with persisted read/write URI permissions creates `VaultX/Backups/Automatic/`, `VaultX/Backups/Manual/`, `Backup_Index.vxi` (non-secret metadata only), and `README.txt`. If a document provider forbids nested creation, it falls back safely to the selected root folder. Retention keeps the latest 4/8/12 automatic backups only after byte-for-byte read-back verification succeeds, and never deletes manual backups or the last valid backup.

## Security Implications
- Neither the Master Password nor the Backup Password is ever stored on disk.
- Even if an attacker extracts `staged_weekly.vxb` and `auto_backup_key.vxk` while the device is locked, decrypting the backup still requires breaking `Argon2id(BackupPassword)`.
- Revoked SAF permissions transition cleanly to `PERMISSION_REVOKED` ("Choose folder again") without crashing or retrying infinitely.

## Compatibility Implications
- `EC` (`secp256r1`), `ECDH`, `SHA-256`, `AES/GCM/NoPadding`, and `DocumentsContract` are all standard on Android API 24+.
- `BackupCodec.decode` transparently supports both `VLTX` v1 and v2 on any replacement device.

## Testing Requirements
- Unit tests for `VLTX` v1/v2 round-trips, byte tampering in every header/ciphertext region, truncation, crafted out-of-bounds KDF parameters, and `RetentionPlanner`.
