#!/usr/bin/env bash
# Prints the version of the next beta and the tag its release notes start from, as
# "version=6.1.5-beta-2" and "previous=v6.1.5-beta-1". Used by .github/workflows/beta.yml.
# Usage: next-beta.sh [base version, e.g. 6.2.0]
set -euo pipefail

base="${1:-}"
base="${base#v}"

tags="$(git ls-remote --tags --refs origin | sed 's|.*refs/tags/v||')"
stable="$(grep -E '^[0-9]+\.[0-9]+\.[0-9]+$' <<< "$tags" | sort -V | tail -1 || true)"
betas="$(grep -E '^[0-9]+\.[0-9]+\.[0-9]+-beta-[0-9]+$' <<< "$tags" || true)"

if [ -z "$base" ]; then
  # The patch after the last stable, or the base the betas are already on when that is higher.
  if [ -n "$stable" ]; then
    next="${stable%.*}.$((${stable##*.} + 1))"
  else
    next="$(sed -n 's/^mod_version=\([0-9.]*\).*/\1/p' gradle.properties)"
  fi
  base="$(printf '%s\n' "$next" "$betas" | sed 's/-beta-.*//' | sort -V | tail -1)"
fi

if ! [[ "$base" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "::error::Invalid base version '$base', expected something like 6.2.0" >&2
  exit 1
fi
# A beta of a version that is already out would count as older than it.
if [ -n "$stable" ] && [ "$(printf '%s\n' "$stable" "$base" | sort -V | tail -1)" = "$stable" ]; then
  echo "::error::Base version $base is not newer than the last stable, $stable" >&2
  exit 1
fi

last="$(sed -n "s/^${base//./\\.}-beta-//p" <<< "$betas" | sort -n | tail -1)"
if [ -n "$last" ]; then
  previous="v$base-beta-$last"
else
  previous="${stable:+v$stable}"
fi

echo "version=$base-beta-$((${last:-0} + 1))"
echo "previous=$previous"
