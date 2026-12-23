#!/usr/bin/env bash
set -euo pipefail

next_version_tag() {
    local current=${1:-}
    if [[ ! "$current" =~ ^v[1-9][0-9]*$ ]]; then
        printf 'Version invalide: %s\n' "$current" >&2
        return 1
    fi
    local code=${current#v}
    if (( ${#code} > 10 )) || (( 10#$code >= 2147483647 )); then
        printf 'VersionCode maximal atteint: %s\n' "$current" >&2
        return 1
    fi
    printf 'v%d\n' "$((10#$code + 1))"
}
