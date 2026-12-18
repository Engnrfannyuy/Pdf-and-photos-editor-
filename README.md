# Pastel Studio

Your cozy pocket creative suite built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

## Features
- **Status Saver** — Grant Scoped Storage (`OpenDocumentTree`) access to WhatsApp / WhatsApp Business `.Statuses` folders, filter (`All` / `Photos` / `Videos` / `Saved`), search, favorite, save via `MediaStore` (`IS_PENDING`), and view in a swipeable **Media3 ExoPlayer** + **Coil** full-screen preview.
- **PDF Reader & Editor** — Open device PDFs (`OpenDocument`) with recent files tracking, zoom/pan `PdfRenderer` view, real page thumbnails, pastel pen/highlighter strokes, draggable sticky notes & plain-text annotations, stamps, per-page undo/redo, search, bookmarks, and safe flattened export via `CreateDocument`.
- **Image Studio** — Non-destructive layer stack with crop ratios, rotation, live `ColorMatrix` filters (`Creamy`, `Warm Blush`, `Matcha`, `Vintage Peach`), pinch-to-zoom/rotate die-cut stickers & custom text layers, doodle brush, `MediaStore` gallery save, and **Make PDF** bridge.

## Download the APK on GitHub
This repository includes a GitHub Actions workflow (`.github/workflows/build-apk.yml`) that automatically builds an installable APK on every push to `main`/`master`, every `v*` tag, or when triggered manually from the **Actions** tab.

1. Open your GitHub repository → **Releases** → **Pastel Studio (Latest Build)**.
2. Download the attached `.apk` (`PastelStudio-release.apk` or `PastelStudio-debug.apk`).
3. You can also download it from **Actions → Build & Publish APK → Artifacts → PastelStudio-APK**.

## Optional: Signed Release Builds
Out of the box, the workflow builds an immediately installable APK signed with the debug keystore if no release secrets are configured.

To publish a production-signed **Release APK** (`PastelStudio-release.apk`), add these three repository secrets under **Settings → Secrets and variables → Actions**:

| Secret Name | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded contents of your upload keystore (`base64 -w 0 my-upload-key.jks`) with alias `upload` |
| `STORE_PASSWORD` | Your keystore password |
| `KEY_PASSWORD` | Your key password |
