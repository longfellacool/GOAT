#!/bin/bash
# GOAT signing setup: run locally on your Mac, never on a public CI runner.
set -euo pipefail
umask 077
dir="$HOME/.config/goat-iptv"
key="$dir/goat-signing.p12"
password="$dir/goat-signing-password.txt"
cert="$dir/goat-signing-cert.pem"
case "${1:-generate}" in
  generate)
    command -v openssl >/dev/null || { echo "OpenSSL is required."; exit 1; }
    mkdir -p "$dir"
    chmod 700 "$dir"
    if [[ -e "$key" || -e "$password" || -e "$cert" ]]; then
      echo "Signing files already exist in $dir. No files changed; do not generate a replacement key."
      exit 1
    fi
    tmp="$(mktemp -d "$dir/setup.XXXXXX")"
    trap 'rm -rf "$tmp"' EXIT
    openssl rand -hex 32 > "$tmp/password.txt"
    openssl req -new -newkey rsa:3072 -nodes -x509 -days 10950 -subj '/CN=GOAT IPTV Release/' \
      -keyout "$tmp/private.pem" -out "$tmp/cert.pem"
    openssl pkcs12 -export -name goat -inkey "$tmp/private.pem" -in "$tmp/cert.pem" \
      -out "$tmp/goat.p12" -passout "file:$tmp/password.txt"
    mv "$tmp/goat.p12" "$key"
    mv "$tmp/password.txt" "$password"
    mv "$tmp/cert.pem" "$cert"
    echo "Permanent signing files created in $dir. Back up the .p12 and its password somewhere secure."
    openssl x509 -in "$cert" -fingerprint -sha256 -noout
    ;;
  copy-key)
    test -f "$key"
    base64 < "$key" | tr -d '\n' | pbcopy
    echo "Copied GOAT_KEYSTORE_BASE64 to the clipboard. Paste into GitHub Actions secrets, not chat."
    ;;
  copy-password)
    test -f "$password"
    tr -d '\r\n' < "$password" | pbcopy
    echo "Copied GOAT_KEYSTORE_PASSWORD to the clipboard. Paste into GitHub Actions secrets, not chat."
    ;;
  clear-clipboard)
    printf '' | pbcopy
    ;;
  *)
    echo "Usage: bash setup-signing-key-macos.sh [generate|copy-key|copy-password|clear-clipboard]"
    exit 1
    ;;
esac
