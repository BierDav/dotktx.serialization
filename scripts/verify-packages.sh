#!/usr/bin/env bash
# Build and run tests/package-smoke against the packages in artifacts/packages (run scripts/pack.sh first).
# The DotKtX.Serialization.* packages are restored into a fresh cache, so an older copy of the same version
# is never tested; other packages are reused read-only from the global cache.
set -euo pipefail
REPO="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
cd "$REPO"
CACHE="$(mktemp -d "${TMPDIR:-/tmp}/dotktx-serialization-packages.XXXXXX")"
trap 'rm -rf "${CACHE:?}"' EXIT
mkdir -p "$CACHE/fallback" "$CACHE/packages"
GLOBAL_PACKAGES="$(DOTNET_CLI_UI_LANGUAGE=en dotnet nuget locals global-packages --list | sed -n 's/^global-packages: //p')"
for directory in "$GLOBAL_PACKAGES"/*; do
  name="$(basename "$directory")"
  case "$name" in dotktx.serialization.*) continue ;; esac
  ln -s "$directory" "$CACHE/fallback/$name"
done
export NUGET_HTTP_CACHE_PATH="$CACHE/http"
export RestorePackagesPath="$CACHE/packages"
export RestoreFallbackFolders="$CACHE/fallback"
project="$REPO/tests/package-smoke/package-smoke.ktproj"
mkdir -p "$REPO/artifacts/verification"
log="$REPO/artifacts/verification/package-smoke.build.log"
if ! dotnet build "$project" --configuration Release --nologo -t:Rebuild >"$log" 2>&1; then
  grep -E "error|warning NU" "$log" | sort -u | head -40; echo "FAILED (full log: $log)"; exit 1
fi
actual="$REPO/artifacts/verification/package-smoke.actual.txt"
dotnet run --project "$project" --configuration Release --no-build --no-restore >"$actual" 2>&1 || { tail -n 20 "$actual"; exit 1; }
diff -u "$REPO/tests/json/expected.txt" "$actual"
echo "PASS package-smoke"
