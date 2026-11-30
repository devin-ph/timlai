# The app requests no INTERNET permission and opts out of system backup

"Nothing leaves the phone" should be something anyone can verify in the manifest, not a promise. The app declares no `INTERNET` permission. The bundled ML Kit pulls it in through `datatransport` (which sends diagnostics over HTTPS), so it is removed with `tools:node="remove"`, and the merged manifest of every release build is checked. `ACCESS_NETWORK_STATE` stays: it opens no socket, and JobScheduler throws on Android 14 if a library's job has a network constraint without it.

Android backs up app data to Google Drive and copies it to new phones without any permission from the app. Since Android 12, `allowBackup="false"` no longer stops device-to-device transfer, so the app also ships `dataExtractionRules` that exclude every domain under both `<cloud-backup>` and `<device-transfer>`, and keeps its database in `getNoBackupFilesDir()`, which is never backed up. Samsung Smart Switch is undocumented and must be tested on a device. OCR text and queries are never written to logcat, including by SQLCipher's own logger.

## Consequences

- Every model the app needs is bundled in the APK, so APK size is a model-selection criterion next to quality and speed.
- The optional VLM is too large to bundle; the user downloads it in a browser and imports the file, which the app verifies by checksum.
- ML Kit text recognition must be the bundled variant (`com.google.mlkit:text-recognition`), not the Play Services variant that downloads its model.
- There is no automatic crash reporting; users export logs themselves.
