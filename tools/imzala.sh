#!/bin/sh
# Kullanım: tools/imzala.sh GİRDİ.apk ÇIKTI.apk
# ELIFBA_ANAHTAR (base64 pfx) ve ELIFBA_SIFRE ortam değişkenleriyle imzalar ve imzayı denetler.
set -eu
if [ -z "${ELIFBA_ANAHTAR:-}" ] || [ -z "${ELIFBA_SIFRE:-}" ]; then
    echo 'ELIFBA_ANAHTAR veya ELIFBA_SIFRE yok. Bakın: docs/yayin.md' >&2
    exit 1
fi
tools=$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort -V | tail -1)
key=$(mktemp)
trap 'rm -f "$key"' EXIT
printf %s "$ELIFBA_ANAHTAR" | base64 -d > "$key"
aligned="$2.hizali"
"${tools}zipalign" -f -P 16 4 "$1" "$aligned"
"${tools}apksigner" sign --ks "$key" --ks-type PKCS12 --ks-pass env:ELIFBA_SIFRE --out "$2" "$aligned"
rm -f "$aligned" "$2.idsig"
"${tools}apksigner" verify --verbose --print-certs "$2"
