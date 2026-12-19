# ADR 0005 - Typography, Schema Migration, Network Policy, and Optional Scope (Appendix D items 12, 15, 16, 17, 18)

## Context
VaultX targets Arabic RTL and English LTR on minSdk 24, evolves its encrypted payload schema from v1 to v2, and enforces strict privacy/permission boundaries.

## Options Considered & Decisions
- **Arabic Font Strategy (ADR 12):** Use platform `FontFamily.Default` (Roboto + Noto Sans Arabic on Android) rather than bundling multi-megabyte font files. Preserves APK size, guarantees OS-level Arabic shaping and ligatures, and scales cleanly at 100%, 130%, and 200% system font sizes.
- **Data Migration Strategy (ADR 15):** `VaultPayloadCodec` explicitly reads `schema` (`1..2`). Version 1 payloads (which lack `customCategories`, `notes`, `tags`, `iconKey`, `deletedAt`, and `avatar`) are decoded with safe defaults and promoted cleanly to `schema = 2` on next write without losing or corrupting existing entries. Future schema bumps must add an explicit migration branch and reject unknown future versions with `VaultFormatException(UNSUPPORTED)`.
- **Optional Autofill Scope (ADR 16):** Deferred to post-V1 phase so core vault stability, backup/restore, and biometric security are never compromised. Will use Android Autofill Framework (`AutofillService`) with strict package/domain matching and never `AccessibilityService`.
- **Optional TOTP Scope (ADR 17):** Deferred to post-V1 phase per spec chapter 39 ("Do not include this feature until the core vault is stable").
- **Network Permission Policy (ADR 18):** `AndroidManifest.xml` declares **zero permissions** and explicitly omits `android.permission.INTERNET`. No network client, analytics SDK, or remote crash reporter is included.

## Security & Compatibility Implications
- Zero network permission guarantees at the OS sandbox level that VaultX cannot transmit vault data.
- Older v1 `.vxb` backups remain restorable in v2+ releases via explicit schema decoding.

## Testing Requirements
- Unit test verifying `VaultPayload` schema v1 JSON decodes cleanly into v2 domain objects and round-trips losslessly.
- UI verification of Arabic RTL, English LTR, mixed-direction credential fields, and 200% font scale.
