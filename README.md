<p align="center">
  <!-- Add your app logo here: docs/image/icon.png -->
  <img src="docs/image/icon.png" alt="Digital Safe logo" width="148" />
</p>

<h1 align="center">Digital Safe</h1>

<p align="center">
  <strong>Own your passwords. Protect your digital life.</strong>
</p>

<p align="center">
  A privacy-focused, local-first Android password manager built to keep your credentials organized and under your control.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Privacy-Local--First-16A085?style=for-the-badge&logo=proton&logoColor=white" alt="Local first" />
</p>

<p align="center">
  <a href="#-overview">Overview</a> ·
  <a href="#-features">Features</a> ·
  <a href="#-security--privacy">Security</a> ·
  <a href="#-getting-started">Getting Started</a> ·
  <a href="#-developer">Developer</a>
</p>

---

## 🔐 Overview

**Digital Safe** is an Android application created to make everyday credential management more organized, private, and convenient. It brings essential tools — login storage, secure notes, password generation, security reviews, and encrypted backups — into one carefully designed experience.

Digital Safe is built around a **local-first philosophy**. The core vault is designed to work on your device without requiring an online account or depending on a cloud service. Your credentials remain under your control, and you decide where to keep the backup files you create.

The interface is designed with attention to clarity and consistency, including light and dark themes and support for both English (LTR) and Arabic (RTL).

## ✨ Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🗝️ Credential Vault</h3>
      <ul>
        <li>Store website and application logins.</li>
        <li>Create, edit, view, search, and organize entries.</li>
        <li>Use favorites, categories, and tags.</li>
        <li>Validate saved website addresses.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>📝 Secure Notes</h3>
      <ul>
        <li>Keep private notes in your vault.</li>
        <li>Manage notes alongside your credentials.</li>
        <li>Keep sensitive information in one place.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🎲 Password Generator</h3>
      <ul>
        <li>Generate strong passwords locally.</li>
        <li>Configure generation options for different needs.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🛡️ Security Center</h3>
      <ul>
        <li>Review weak or reused passwords.</li>
        <li>Identify old, empty, or incomplete credentials.</li>
        <li>Get a local overview of security improvements.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>📦 Encrypted Backup &amp; Restore</h3>
      <ul>
        <li>Create encrypted vault backups.</li>
        <li>Use manual and scheduled backup workflows.</li>
        <li>Restore using supported merge or replace strategies.</li>
        <li>Manage backup files through Android file access.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🔒 Device Protection</h3>
      <ul>
        <li>Optional biometric unlock on supported devices.</li>
        <li>Automatic and screen-off locking options.</li>
        <li>Optional screenshot protection.</li>
        <li>Clipboard clearing controls for copied secrets.</li>
      </ul>
    </td>
  </tr>
</table>

### 🎨 Personalization & Accessibility

- 🌗 Light and dark appearance modes.
- 🌍 English and Arabic localization.
- ↔️ Left-to-right and right-to-left layout support.
- 🎨 Optional Android dynamic colors on supported versions.
- ♿ Motion and interface behavior designed with accessibility in mind.

## 🛡️ Security & Privacy

Security is a central part of Digital Safe's design. The project includes the following security technologies and approaches:

| Technology | Purpose |
|---|---|
| **Argon2id** | Master-password-based key derivation |
| **AES-GCM** | Authenticated encryption for protected data |
| **Data Encryption Key** | Separates vault data encryption from the master-password-derived key |
| **AndroidX Biometric** | Biometric authentication on supported devices |
| **Encrypted backups** | Protects exported vault backup data |

🔐 **Your vault, your control:** the core experience is designed for local use and does not require a remote account.

> **Security note:** These details describe the project's implementation and design goals. They do not represent independent security certification or a completed external audit. No software can guarantee absolute security; keep important backups in a safe location.

## 🧰 Technology Stack

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Material%203-6750A4?style=flat-square&logo=materialdesign&logoColor=white" alt="Material 3" />
  <img src="https://img.shields.io/badge/Android-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Gradle-02303A?style=flat-square&logo=gradle&logoColor=white" alt="Gradle" />
</p>

- **Platform:** Android
- **Language:** Kotlin
- **UI toolkit:** Jetpack Compose
- **Design system:** Material 3
- **Preferences:** Android DataStore
- **Background work:** WorkManager
- **Biometrics:** AndroidX Biometric
- **Cryptography:** Argon2id and AES-GCM

## 🚧 Project Status

Digital Safe is actively being developed. Core application flows and the main interface are present in the source code. The current development branch has not yet completed full build and physical-device verification.

The following capabilities are deferred and should not be considered available features yet:

- Android Autofill **saving** of new credentials (fill-only Autofill source is implemented; not yet Gradle/device-verified).
- Built-in TOTP authenticator.

Before considering a release production-ready, the project should pass its automated checks and be verified on physical devices across supported Android versions, languages, themes, and accessibility settings.

## 🚀 Getting Started

### Prerequisites

- A recent stable version of Android Studio.
- Android SDK configured for the project.
- A JDK version compatible with the project's Gradle and Android Gradle Plugin configuration.

### Clone the repository

```bash
git clone https://github.com/imaddevloper/Digital-Safe.git
cd Digital-Safe
```

### Build and run unit tests

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

### Run Android lint

```bash
./gradlew :app:lintDebug
```

Open the project in Android Studio to run it on an emulator or a connected Android device.

> ℹ️ These are contributor commands, not a statement that the current branch has already built successfully. Report build and test results only after running the commands.

## 📁 Repository Structure

```text
.
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/vaultx/app/
│       │   └── res/
│       ├── test/
│       └── androidTest/
├── docs/
│   └── REDESIGN_BRIEF_STATUS.md
├── gradle/
├── PROGRESS.md
└── README.md
```

The current Android source package is `com.vaultx.app`. **Digital Safe** is the product name; some legacy internal identifiers may remain during the ongoing transition.

## 🤝 Contributing

Suggestions, bug reports, and thoughtful contributions are welcome.

1. Preserve existing vault, encryption, and backup behavior.
2. Keep core offline workflows independent of network services.
3. Check both Arabic RTL and English LTR layouts.
4. Add or update tests when changing security-sensitive code.
5. Explain behavior, assumptions, and limitations clearly.

## 👨‍💻 Developer

<p align="center">
  <strong>zelbouni Imad Eddie</strong><br />
  Creator &amp; Developer of Digital Safe
</p>

<p align="center">
  Built with a passion for privacy, Android development, and thoughtful software design.
</p>

## ⚠️ Disclaimer

Digital Safe is an evolving software project. Review the source code and understand its current limitations before relying on it for critical credentials. Maintain secure, independent backups of important information.

---

<p align="center">
  <strong>Digital Safe PASSWORD MANAGER</strong><br />
  <sub>Privacy-first · Local-first · Your digital life, under your control.</sub>
</p>
