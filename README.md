# Effective Robot (Android)

Effective Robot is a standalone Android app for running SQL and remote scripts from a single UI. It is built with Kotlin + Jetpack Compose and runs without any backend services.

## What It Does

- **SQLite SQL runner**: Execute SQL directly against a local SQLite database stored on the device.
- **SSH script runner**: Connect to a server over SSH and run scripts/commands with host key verification.
- **Script templates**: Save, search, and reuse scripts along with SSH connection details and instructions.
- **Known-hosts manager**: Scan, store, and manage SSH host keys in-app.

## How It Works (No Backend)

- SQL queries run locally using SQLite.
- Script execution runs remotely over SSH using credentials supplied by the user.
- Host key verification is enforced via a local `known_hosts` file stored in app storage.

## Requirements

- JDK 17
- Android SDK (platform-tools, platform 34, build-tools 34.0.0)

## Build and Run

### Windows

1. Run the setup script:
   ```powershell
   .\scripts\setup-windows.ps1
   ```
2. Build / test:
   ```powershell
   .\gradlew testDebugUnitTest
   .\gradlew assembleDebug
   ```

### Linux

1. Run the setup script:
   ```bash
   chmod +x ./scripts/setup-linux.sh
   ./scripts/setup-linux.sh
   ```
2. Build / test:
   ```bash
   ./gradlew testDebugUnitTest
   ./gradlew assembleDebug
   ```

### macOS

1. Run the setup script:
   ```bash
   chmod +x ./scripts/setup-macos.sh
   ./scripts/setup-macos.sh
   ```
2. Build / test:
   ```bash
   ./gradlew testDebugUnitTest
   ./gradlew assembleDebug
   ```

## Notes

- The default SQLite database name is `app.db` (editable in the SQL tab).
- SSH host keys must be scanned and stored before running a script.
- Release signing uses keys defined in `local.properties` and the keystore under `keystore/`.

## License

Personal use and redistribution are permitted. Commercial derivative use requires a paid license from the Developer. See `LICENSE` and `LICENSE_COMMERCE.md` for full terms and request template.
