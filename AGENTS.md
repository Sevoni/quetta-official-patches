# AGENTS.md

Working notes for AI agents and contributors in this repository.

This is a standalone [Morphe](https://morphe.software) patch bundle for **Quetta Browser 2.2.8**
(`net.quetta.browser.official`, versionCode `1560327`, `arm64-v8a`, minSdk 29).

## Layout

| path | what |
|---|---|
| `patches/src/main/kotlin/app/quetta/patches/` | Quetta patch sources (`shared/Constants.kt`, `misc/`, `player/`, `privacy/`, `splash/`) |
| `extensions/extension/src/main/java/app/quetta/extension/` | Extension classes bundled into `extensions/extension.mpe` |
| `patches/build.gradle.kts` | Project metadata (`about`) and patch tasks |
| `.github/workflows/release.yml` | Semantic-release workflow: builds, signs, releases, updates generated files |
| `.github/workflows/build_pull_request.yml` | PR build check |
| `.github/workflows/open_pull_request.yml` | Opens `dev` → `main` PR |
| `.github/scripts/generate_patches_readme.py` | Generates the README patch table and `PATCHES.md` |
| `README.md`, `PATCHES.md`, `patches-list.json`, `patches-bundle.json`, `CHANGELOG.md` | Generated/updated by the release workflow; do not hand-edit the generated sections |
| `RELEASE.md` | First-release checklist for GitHub and the Morphe website |
| `REPORT.md` | Detailed Russian analysis and verification report |

## Build

Build order is load-bearing: `:patches:generatePatchesList` **before** `:patches:buildAndroid`.
Reversed, the bundle can miss dex entries.

```powershell
$env:ANDROID_HOME = 'C:\Android\Sdk'
.\gradlew.bat :patches:generatePatchesList :patches:buildAndroid
```

Artifact: `patches/build/libs/patches-<version>.mpp`.

Apply with Morphe Desktop CLI (for example with the saved local signing key in `signing/`, which is
gitignored):

```powershell
java -Xmx5g -jar work\tools\morphe-desktop-2.9.0-all.jar patch `
  QuettaBrowser-2.2.8-156032-arm64-v8a.apk `
  -p patches\build\libs\patches-1.0.0.mpp `
  -o work\out\quetta-patched.apk --validate `
  --keystore=signing\morphe.keystore --keystore-entry-alias=morphe `
  --keystore-password=<password from signing\README.md> --keystore-entry-password=<password from signing\README.md>
```

## Patch rules

- Assert before writing; fail loudly on mismatch.
- Require exactly one fingerprint match; do not pin immediates, resources indices or offsets.
- Prefer minimal, length-preserving dex edits; replace the relevant constant rather than inserting
  before a branch target (branches jump over inserted instructions).
- Patch the callee, not every caller.
- Keep patches idempotent / clearly fail on unsupported app builds.
- Do not claim runtime verification without a device observation. Label evidence as **static**,
  **packaging** or **runtime**.

## Release rules

- Never commit `signing/`, `morphe-signing.key`, `work/`, APKs, keystores or passwords.
  `morphe-signing.pub` is the public release verification key and belongs in git.
- Use Conventional Commits (`feat:`, `fix:`, `perf:`, `bump:`, `chore:`) so semantic-release
  chooses the right version. `chore:` does not create a release.
- Do not manually edit generated release files (`patches-list.json`, `patches-bundle.json`,
  `README.md` patch table, `PATCHES.md`, `CHANGELOG.md`); let `release.yml` regenerate them.
- GitHub Actions needs `contents: write`, `pull-requests: write` and the `MORPHE_SIGNING_KEY`
  secret for signed releases. See `RELEASE.md`.
