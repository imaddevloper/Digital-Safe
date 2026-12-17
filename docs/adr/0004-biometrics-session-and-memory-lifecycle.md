# ADR 0004 - Biometrics, In-Memory Search, and Session Lifecycle (Appendix D items 6, 13, 14)

## Context
VaultX must offer biometric unlock without permitting weak convenience biometrics, search credentials without writing a plaintext index to disk, and guarantee clean session locking and key zeroing across backgrounding, screen-off, and process death.

## Options Considered
1. **BiometricPrompt with `BIOMETRIC_WEAK` or `DEVICE_CREDENTIAL` fallback** — Rejected: weakens vault key release to convenience face unlock or device PIN.
2. **Encrypted SQLite FTS index on disk** — Rejected for V1: adds SQLCipher complexity and metadata leakage surface.
3. **Keystore `BIOMETRIC_STRONG` DEK Wrapping + In-Memory Search + Monotonic Auto-Lock (Chosen)**

## Decision
- **Biometrics (ADR 6):** `BiometricManager.canAuthenticate(BIOMETRIC_STRONG)` is checked before offering biometric enrollment or unlock. A 256-bit AES-GCM key in `AndroidKeyStore` (`setUserAuthenticationRequired(true)`, `AUTH_BIOMETRIC_STRONG`, `setInvalidatedByBiometricEnrollment(true)`) wraps the vault `DEK` into `biometric.vxbk`. Enrollment changes permanently invalidate the Keystore key and clear `biometric.vxbk`, requiring Master Password unlock and re-enrollment. Master Password is always preserved as primary fallback.
- **Search (ADR 13):** Search runs strictly in memory over decrypted `LoginEntry` and `SecureNote` records while `VaultState.Unlocked`. Passwords are never included in search matching. No plaintext disk index is maintained.
- **Memory & Lock Lifecycle (ADR 14):** `VaultService` stores `DEK` and decrypted payload only in memory during `VaultState.Unlocked` (never saved in `SavedStateHandle`, navigation arguments, or DataStore). `SessionAutoLockController` uses `SystemClock.elapsedRealtime()` for configurable timeouts (`IMMEDIATE`, `30s`, `1m`, `5m`, `15m`, `MANUAL`) plus `Intent.ACTION_SCREEN_OFF` receiver. `FLAG_SECURE` defaults to `true` (configurable in Settings).

## Security Implications
- Process death always restarts in `VaultState.Locked`.
- `lock()` nulls the session reference and zeroes the `DEK` byte array under the same lock monitor used during payload encryption.
- JVM `String` immutability remains a documented limitation (spec 11.3); password inputs use `CharArray` in cryptographic paths and are zeroed in `finally` blocks.

## Compatibility Implications
- `setUserAuthenticationParameters(0, AUTH_BIOMETRIC_STRONG)` is gated on `Build.VERSION.SDK_INT >= 30`, with `setUserAuthenticationValidityDurationSeconds(-1)` on API 24–29.

## Testing Requirements
- Unit tests for `SessionAutoLockController` timeout transitions, screen-off locking, and `VaultService` lock/DEK-zeroing behavior.
- Manual/device-matrix verification on devices with strong fingerprint, weak-only face unlock, and no biometrics.
