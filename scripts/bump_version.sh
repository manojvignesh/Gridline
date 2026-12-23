#!/usr/bin/env bash
set -euo pipefail

# Updates gridline.versionName and gridline.versionCode in gradle.properties
# so releases and APK artifacts stay aligned with the release tag.
# Usage: ./scripts/bump_version.sh vMAJOR.MINOR.PATCH

TAG="${1:?Usage: ./scripts/bump_version.sh vMAJOR.MINOR.PATCH}"
VERSION="${TAG#v}"
IFS='.' read -r MAJOR MINOR PATCH <<< "$VERSION"

if [[ -z "${MAJOR:-}" || -z "${MINOR:-}" || -z "${PATCH:-}" ]] || \
   [[ ! "$MAJOR" =~ ^[0-9]+$ || ! "$MINOR" =~ ^[0-9]+$ || ! "$PATCH" =~ ^[0-9]+$ ]]; then
  echo "Invalid version tag: $TAG (expected vMAJOR.MINOR.PATCH)" >&2
  exit 1
fi

VERSION_CODE=$((MAJOR * 10000 + MINOR * 100 + PATCH))
PROPS_FILE="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)/gradle.properties"

python3 - "$PROPS_FILE" "$VERSION" "$VERSION_CODE" <<'PY'
import pathlib, re, sys

path = pathlib.Path(sys.argv[1])
version_name = sys.argv[2]
version_code = sys.argv[3]

text = path.read_text()
text, n_code = re.subn(
    r'^gridline\.versionCode\s*=\s*\d+',
    f'gridline.versionCode={version_code}',
    text,
    count=1,
    flags=re.MULTILINE,
)
text, n_name = re.subn(
    r'^gridline\.versionName\s*=\s*.+$',
    f'gridline.versionName={version_name}',
    text,
    count=1,
    flags=re.MULTILINE,
)

if n_code != 1 or n_name != 1:
    sys.exit(f"Failed to update version fields in {path.name} (code={n_code}, name={n_name})")

path.write_text(text)
print(f"Updated {path.name} -> gridline.versionName={version_name}, gridline.versionCode={version_code}")
PY
