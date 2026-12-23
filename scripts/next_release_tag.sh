#!/usr/bin/env bash
set -euo pipefail

# Computes the next semantic version tag (vMAJOR.MINOR.PATCH).
# Falls back to gridline.versionName in gradle.properties when no git tag exists yet.
# Usage: ./scripts/next_release_tag.sh [major|minor|patch]

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BUMP="${1:-patch}"
LATEST_TAG="$(git -C "$ROOT_DIR" tag -l 'v[0-9]*.[0-9]*.[0-9]*' --sort=-v:refname | head -n 1 || true)"

if [[ -n "$LATEST_TAG" ]]; then
  VERSION="${LATEST_TAG#v}"
else
  VERSION="$(sed -n 's/^gridline\.versionName *= *\([^[:space:]]*\).*$/\1/p' "$ROOT_DIR/gradle.properties" | head -n 1 || true)"
  if [[ -z "$VERSION" ]]; then
    echo "v0.1.0"
    exit 0
  fi
fi

IFS='.' read -r MAJOR MINOR PATCH <<< "$VERSION"

if [[ -z "${MAJOR:-}" || -z "${MINOR:-}" || -z "${PATCH:-}" ]] || \
   [[ ! "$MAJOR" =~ ^[0-9]+$ || ! "$MINOR" =~ ^[0-9]+$ || ! "$PATCH" =~ ^[0-9]+$ ]]; then
  echo "Invalid base version: $VERSION (expected MAJOR.MINOR.PATCH)" >&2
  exit 1
fi

case "$BUMP" in
  major)
    MAJOR=$((MAJOR + 1))
    MINOR=0
    PATCH=0
    ;;
  minor)
    MINOR=$((MINOR + 1))
    PATCH=0
    ;;
  patch)
    PATCH=$((PATCH + 1))
    ;;
  *)
    echo "Unknown bump type: $BUMP (expected major, minor, or patch)" >&2
    exit 1
    ;;
esac

echo "v${MAJOR}.${MINOR}.${PATCH}"
