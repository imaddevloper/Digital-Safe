# Fonts

- **Latin**: Inter Regular/Medium/SemiBold/Bold, unmodified OTF files in `app/src/main/res/font/` (SIL OFL 1.1, license text in `docs/licenses/Inter-OFL-1.1.txt`). Adds roughly 2.4 MB to the APK; subset to Latin if size matters.
- **Arabic**: not bundled yet. The build environment had no network and no Arabic font on disk, so Arabic currently renders with Android's system Arabic font via per-glyph fallback.
- To add IBM Plex Sans Arabic (OFL): put `ibm_plex_sans_arabic_{regular,medium,semibold,bold}.ttf` in `res/font/`, add its OFL text to `docs/licenses/`, then in `Type.kt` define an Arabic `FontFamily` and use it for Arabic text (e.g. choose the family from the active language tag) while keeping Inter for Latin. Test mixed Arabic + Latin + digits lines on a device.
