#!/usr/bin/env bash
# Rebuilds the locally patched MII MTB package for the MII FHIR validator, and optionally installs it.
#
# Why: kerndatensatz.mtb#2026.0.1 depends on kerndatensatz.base#2026.0.0 (and patho#2026.0.0, which also pulls
# base 2026.0.0). The ValueSet mii-vs-diagnose-icd10gm in base 2026.0.0 allows ICD-10-GM 2009-2025 only, so every
# ICD-10-GM 2026 diagnosis code fails. base 2026.0.1 adds 2026. The patch changes only those two dependency lines.
# See README.md next to this script.
#
# Usage:
#   fhir-validator/patch-mtb-package.sh [--out <dir>] [--install <mii-fhir-validator checkout>]
#
#   --out      where the patched .tgz is written (default: a new temporary directory)
#   --install  copies the .tgz into <checkout>/igs/, backs up <checkout>/.env and points IG_PARAMS at the file
#              (the container must then be recreated: docker compose --profile blaze up -d)
set -euo pipefail

PKG=de.medizininformatikinitiative.kerndatensatz.mtb
VERSION=2026.0.1
SOURCE_URL="https://packages.simplifier.net/${PKG}/${VERSION}"
SOURCE_SHA256=f3297cbd550f08e4a538cfdbd4af80eccf94b28be997d81c45baa4b93998f526
BASE=de.medizininformatikinitiative.kerndatensatz.base
PATHO=de.medizininformatikinitiative.kerndatensatz.patho
OUT_NAME="${PKG}-${VERSION}-base2026.0.1.tgz"

out_dir=""
install_dir=""
while [ $# -gt 0 ]; do
  case "$1" in
    --out) out_dir="$2"; shift 2 ;;
    --install) install_dir="$2"; shift 2 ;;
    -h|--help) sed -n '2,16p' "$0"; exit 0 ;;
    *) echo "unknown argument: $1" >&2; exit 2 ;;
  esac
done

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
[ -n "$out_dir" ] || out_dir=$(mktemp -d)
mkdir -p "$out_dir"

echo "Downloading ${PKG}#${VERSION}"
curl -sSfL -m 120 -o "$work/original.tgz" "$SOURCE_URL"
echo "${SOURCE_SHA256}  $work/original.tgz" | sha256sum -c --quiet - \
  || { echo "The downloaded package is not the one this patch was written for." >&2; exit 1; }

mkdir "$work/x"
tar -xzf "$work/original.tgz" -C "$work/x" --warning=no-unknown-keyword

# Change exactly the two dependency versions; fail if the package does not look as expected.
python3 -I - "$work/x/package/package.json" "$BASE" "$PATHO" <<'PY'
import json, sys
path, base, patho = sys.argv[1:4]
text = open(path, encoding="utf-8").read()
deps = json.loads(text)["dependencies"]
for name, old in ((base, "2026.0.0"), (patho, "2026.0.0")):
    if deps.get(name) != old:
        sys.exit(f"{name} is {deps.get(name)!r}, expected {old!r}: not patching")
for name, old, new in ((base, "2026.0.0", "2026.0.1"), (patho, "2026.0.0", "2026.0.2")):
    line_old = f'"{name}": "{old}"'
    if text.count(line_old) != 1:
        sys.exit(f"cannot find exactly one {line_old}")
    text = text.replace(line_old, f'"{name}": "{new}"')
open(path, "w", encoding="utf-8").write(text)
deps = json.loads(text)["dependencies"]
print(f"  {base}: {deps[base]}\n  {patho}: {deps[patho]}")
PY

# Deterministic archive: same input, same bytes.
tar --sort=name --mtime='2026-01-01 00:00Z' --owner=0 --group=0 --numeric-owner --no-xattrs \
    -cf - -C "$work/x" package | gzip -n > "$out_dir/$OUT_NAME"
echo "Patched package: $out_dir/$OUT_NAME"
sha256sum "$out_dir/$OUT_NAME"

if [ -n "$install_dir" ]; then
  env_file="$install_dir/.env"
  [ -f "$env_file" ] || { echo "no .env in $install_dir" >&2; exit 1; }
  mkdir -p "$install_dir/igs"
  cp "$out_dir/$OUT_NAME" "$install_dir/igs/"
  backup="$env_file.bak-$(date +%Y%m%d-%H%M%S)"
  cp "$env_file" "$backup"
  if grep -q "^IG_PARAMS=.*-ig /igs/${OUT_NAME}" "$env_file"; then
    echo "IG_PARAMS already uses /igs/${OUT_NAME}"
  elif grep -q "^IG_PARAMS=.*-ig ${PKG}#${VERSION}" "$env_file"; then
    sed -i "/^IG_PARAMS=/s|-ig ${PKG}#${VERSION}|-ig /igs/${OUT_NAME}|" "$env_file"
    echo "IG_PARAMS now loads /igs/${OUT_NAME} (backup: $backup)"
  else
    echo "IG_PARAMS does not load ${PKG}#${VERSION}; add -ig /igs/${OUT_NAME} yourself (see README.md)" >&2
    exit 1
  fi
  echo "Now recreate the validator: (cd $install_dir && docker compose --profile blaze up -d)"
fi
