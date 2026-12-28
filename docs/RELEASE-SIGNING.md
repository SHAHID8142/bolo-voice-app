# Release Signing Setup — বলো (Bolo)

One-time setup to enable signed GitHub Releases and 1-tap verified in-app updates on your OnePlus 11R.

> **Security Floor:** Never copy the keystore `.jks` file, passwords, or base64 output into this Git repository or chat.

## 1. Create Your Persistent Release Keystore (Outside the Repo)

Run on your Mac (creates `~/.bolo-keys/bolo-release.jks` — back this file and its passwords up in your password manager!):

```bash
mkdir -p ~/.bolo-keys && chmod 700 ~/.bolo-keys
/opt/homebrew/opt/openjdk@21/bin/keytool -genkeypair -v \
  -keystore ~/.bolo-keys/bolo-release.jks \
  -storetype PKCS12 \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -alias bolo-release \
  -dname "CN=Shahidul Islam, O=Bolo, C=BD"
```

## 2. Upload the 4 GitHub Actions Secrets (`SHAHID8142/bolo-voice-app`)

Using `gh` CLI (passwords entered securely via prompt, never saved in shell history or repo):

```bash
base64 -i ~/.bolo-keys/bolo-release.jks | tr -d '\n' | gh secret set BOLO_KEYSTORE_BASE64 --repo SHAHID8142/bolo-voice-app
gh secret set BOLO_KEY_ALIAS --body "bolo-release" --repo SHAHID8142/bolo-voice-app
gh secret set BOLO_KEYSTORE_PASSWORD --repo SHAHID8142/bolo-voice-app
gh secret set BOLO_KEY_PASSWORD --repo SHAHID8142/bolo-voice-app
```

## 3. Cut a Signed Release

Push a semantic version tag (e.g., `v0.1.1`):

```bash
git tag -a v0.1.1 -m "Release v0.1.1"
git push origin v0.1.1
```

GitHub Actions automatically builds `bolo-v0.1.1.apk`, signs it with your keystore, verifies it with `apksigner`, generates `SHA256SUMS.txt`, and publishes both on GitHub Releases. Install the signed Release APK once on your OnePlus 11R — every future tag (`v0.2.0`, `v0.3.0`, …) updates inside Bolo with 1 tap after passing all 3 integrity gates.
