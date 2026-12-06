#!/usr/bin/env bash
# Sign the UNSIGNED release APK for DSTV with the release key, then verify the signer.
#
# Usage: scripts/sign_release_apk.sh <unsigned.apk> <out.apk>
#
# Run by the tag-only `sign-release` job in .github/workflows/android-apk.yml
# (and rehearsed with a throwaway key on every APK build).
#
# Inputs (from environment):
#   ANDROID_RELEASE_KEYSTORE_BASE64    keystore file (PKCS12 or JKS), base64
#   ANDROID_RELEASE_KEYSTORE_PASSWORD  keystore store password
#   ANDROID_RELEASE_KEY_ALIAS          signing key alias
#   ANDROID_RELEASE_KEY_PASSWORD       optional; defaults to keystore password
#   ANDROID_RELEASE_CERT_PIN_FILE      optional; overrides tvApp/release-signing-cert.sha256
#                                      (used only by the throwaway signing rehearsal)
#   ANDROID_BUILD_TOOLS                optional; defaults to newest stable build-tools
#                                      under $ANDROID_HOME
set -euo pipefail

die() { echo "::error::$*" >&2; exit 1; }

[ "$#" -eq 2 ] || die "usage: $0 <unsigned.apk> <out.apk>"
in=$1 out=$2
[ -f "$in" ] || die "no such APK: $in"
[ ! -e "$out" ] || die "refusing to overwrite $out"

root=$(cd "$(dirname "$0")/.." && pwd)
pin_file="${ANDROID_RELEASE_CERT_PIN_FILE:-$root/tvApp/release-signing-cert.sha256}"

# SHA-256 of the repo-tracked debug.keystore certificate (alias: debug):
#   keytool -list -v -keystore debug.keystore -storepass android -alias debug
debug_cert=ad121178e8fb24c03eb2e43880348d2f2fa4e5155e1f5a4f8ea28bdcd69a12b5

# --- pinned release certificate ----------------------------------------------
[ -f "$pin_file" ] \
  || die "no pinned release certificate ($pin_file): commit its SHA-256 as tvApp/release-signing-cert.sha256"
pin=$(grep -v '^[[:space:]]*#' "$pin_file" | grep -m1 '[^[:space:]]' | tr -d ': \t\r' | tr 'A-F' 'a-f' || true)
[[ "$pin" =~ ^[0-9a-f]{64}$ ]] \
  || die "$pin_file holds no SHA-256 fingerprint (64 hex digits, colons allowed)"
[ "$pin" != "$debug_cert" ] \
  || die "the pinned release certificate is the PUBLIC debug.keystore certificate — refusing to sign release with it"

# --- secrets -----------------------------------------------------------------
for v in ANDROID_RELEASE_KEYSTORE_BASE64 ANDROID_RELEASE_KEYSTORE_PASSWORD ANDROID_RELEASE_KEY_ALIAS; do
  [ -n "${!v:-}" ] \
    || die "$v is not set — configure it in the android-release GitHub environment"
done
export ANDROID_RELEASE_KEY_PASSWORD="${ANDROID_RELEASE_KEY_PASSWORD:-$ANDROID_RELEASE_KEYSTORE_PASSWORD}"

# --- SDK build-tools ---------------------------------------------------------
if [ -z "${ANDROID_BUILD_TOOLS:-}" ]; then
  [ -n "${ANDROID_HOME:-}" ] || die "neither ANDROID_BUILD_TOOLS nor ANDROID_HOME is set"
  ANDROID_BUILD_TOOLS=$(ls -d "$ANDROID_HOME"/build-tools/*/ 2>/dev/null \
    | grep -E '/[0-9]+\.[0-9]+\.[0-9]+/$' | sort -V | tail -n1 || true)
fi
bt=${ANDROID_BUILD_TOOLS%/}
apksigner="$bt/apksigner" zipalign="$bt/zipalign" aapt2="$bt/aapt2"
[ -x "$apksigner" ] && [ -x "$zipalign" ] && [ -x "$aapt2" ] \
  || die "no apksigner + zipalign + aapt2 in ${bt:-<none>}"
echo "apksigner: $apksigner"

# --- input sanity checks -----------------------------------------------------
if "$apksigner" verify "$in" >/dev/null 2>&1; then
  die "$in is already signed — CI release APKs must be unsigned before sign-release"
fi
badging=$("$aapt2" dump badging "$in") || die "aapt2 cannot read $in"
! grep -q '^application-debuggable' <<< "$badging" \
  || die "$in is debuggable — never sign a debuggable APK with the release key"

# --- sign --------------------------------------------------------------------
work=$(mktemp -d "${RUNNER_TEMP:-${TMPDIR:-/tmp}}/dstv-sign.XXXXXX")
trap 'rm -rf "$work"' EXIT
chmod 700 "$work"
ks="$work/release.keystore"
( umask 077; printf '%s' "$ANDROID_RELEASE_KEYSTORE_BASE64" | base64 -d > "$ks" ) \
  || die "ANDROID_RELEASE_KEYSTORE_BASE64 is not valid base64"
[ -s "$ks" ] || die "ANDROID_RELEASE_KEYSTORE_BASE64 decodes to an empty file"

"$apksigner" sign \
  --ks "$ks" \
  --ks-key-alias "$ANDROID_RELEASE_KEY_ALIAS" \
  --ks-pass env:ANDROID_RELEASE_KEYSTORE_PASSWORD \
  --key-pass env:ANDROID_RELEASE_KEY_PASSWORD \
  --alignment-preserved true \
  --v4-signing-enabled false \
  --out "$out" \
  "$in" \
  || { rm -f "$out"; die "apksigner failed (check keystore password, alias, or build-tools >= 35.0.0)"; }

if "$zipalign" -c -P 16 4 "$in" >/dev/null 2>&1; then
  "$zipalign" -c -P 16 4 "$out" >/dev/null 2>&1 \
    || { rm -f "$out"; die "signing broke 16 KB page alignment of native libraries"; }
else
  "$zipalign" -c 4 "$out" >/dev/null 2>&1 \
    || { rm -f "$out"; die "the signed APK is not 4-byte aligned"; }
fi

# --- verify signer matches pinned certificate --------------------------------
report=$("$apksigner" verify --verbose --print-certs "$out" 2>&1) \
  || { rm -f "$out"; sed 's/^/  apksigner: /' <<< "$report" >&2; die "the signed APK failed verification"; }
signers=$(grep -i 'certificate SHA-256 digest:' <<< "$report" \
  | sed 's/.*[Dd][Ii][Gg][Ee][Ss][Tt]:[[:space:]]*//' | tr -d ': \t\r' | tr 'A-F' 'a-f' \
  | sort -u || true)
if [ "$signers" != "$pin" ]; then
  rm -f "$out"
  sed 's/^/  apksigner: /' <<< "$report" >&2
  die "signed with [$(tr '\n' ' ' <<< "$signers")] but pinned certificate is $pin"
fi
grep -Eiq '^Verified using v(2|3)(\.[0-9]+)? scheme.*:[[:space:]]*true[[:space:]]*$' <<< "$report" \
  || { rm -f "$out"; sed 's/^/  apksigner: /' <<< "$report" >&2; die "no v2 or v3 signature verified"; }
grep -Ei '^(Verified using|.*certificate (DN|SHA-256 digest))' <<< "$report" || true
echo "signed: $out"
