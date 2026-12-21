#!/usr/bin/env bash
# Run from any working directory; additional arguments are passed to dotnet build.
# Building Json also builds Core, which it references.
set -euo pipefail
REPO="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
cd "$REPO"
exec dotnet build "$REPO/src/DotKtX.Serialization.Json/DotKtX.Serialization.Json.ktproj" --configuration Release "$@"
