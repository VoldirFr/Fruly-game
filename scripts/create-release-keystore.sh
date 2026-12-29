#!/usr/bin/env bash
set -euo pipefail

if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/keytool" ]]; then
    KEYTOOL="$JAVA_HOME/bin/keytool"
elif command -v keytool >/dev/null 2>&1; then
    KEYTOOL=$(command -v keytool)
else
    echo 'keytool est introuvable. Installe un JDK.' >&2
    exit 1
fi

OUTPUT=${FRULY_KEYSTORE:-$HOME/.fruly/fruly-release.jks}
ALIAS=${FRULY_KEY_ALIAS:-frulyrelease}
if [[ "$OUTPUT" != /* ]]; then
    echo 'Le chemin du keystore doit être absolu.' >&2
    exit 1
fi
if [[ -e "$OUTPUT" ]]; then
    echo "Refus d’écraser le keystore existant: $OUTPUT" >&2
    exit 1
fi

mkdir -p "$(dirname "$OUTPUT")"
chmod 700 "$(dirname "$OUTPUT")"
if ! "$KEYTOOL" -genkeypair -v \
    -keystore "$OUTPUT" \
    -alias "$ALIAS" \
    -keyalg RSA \
    -keysize 3072 \
    -validity 10000 \
    -storetype JKS; then
    rm -f "$OUTPUT"
    exit 1
fi
chmod 600 "$OUTPUT"
printf '\nKeystore créé: %s\n' "$OUTPUT"
printf 'Alias: %s\n' "$ALIAS"
printf 'Définis FRULY_KEYSTORE et FRULY_KEY_ALIAS, puis renseigne localement FRULY_STORE_PASSWORD et FRULY_KEY_PASSWORD.\n'
printf 'Ne commit jamais ce keystore et ne partage pas ses mots de passe.\n'
