#!/usr/bin/env bash
# Run from any working directory; additional arguments are passed to dotnet pack.
set -euo pipefail
REPO="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
cd "$REPO"
for project in DotKtX.Serialization.Core DotKtX.Serialization.Json; do
  dotnet pack "$REPO/src/$project/$project.ktproj" --configuration Release "$@"
done
