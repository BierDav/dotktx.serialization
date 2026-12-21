# DotKtX.Serialization

A CLR port of `kotlinx.serialization` **1.13.0** (core and JSON) for DotKt, built from Kotlin MPP sources
with `DotKt.Sdk.Mpp` **0.9.41-rc2**. It is the first DotKtX port that relies on DotKt compiler-plugin support
(`DotKtCompilerPlugin`, available since 0.9.27): `@Serializable` classes are processed by the stock Kotlin
serialization compiler plugin running inside kotc.

As upstream publishes `kotlinx-serialization-core` and `kotlinx-serialization-json` from one repository,
this repository produces two packages with one shared version (`0.1.0-rc2+1.13.0`, experimental):

| Package (= assembly) | Upstream module | Contents |
|---|---|---|
| `DotKtX.Serialization.Core` | `kotlinx-serialization-core` | runtime library, descriptors, built-in serializers, and the bundled compiler plugin |
| `DotKtX.Serialization.Json` | `kotlinx-serialization-json` | the `Json` format; depends on `DotKtX.Serialization.Core` |

The Kotlin packages remain `kotlinx.serialization` and `kotlinx.serialization.json`. For JSON, one
reference is enough:

```xml
<PackageReference Include="DotKtX.Serialization.Json" Version="0.1.0-rc2" />
```

Core's `buildTransitive` props register the bundled compiler plugin, so every project that sees Core
(directly or through Json) runs it. Both packages depend on the exact `DotKt.Stdlib` version they were
built with (DotKt 0.9.x has no stable ABI).

## Status

The plugin path works end to end on the CLR. `scripts/verify.sh` runs three functional tests, each
compared against its `expected.txt`:

| Test | Covers |
|---|---|
| `tests/plugin-smoke` | generated `$serializer` classes, descriptors, `@SerialName`, optional properties with defaults, nested classes, collections, generic classes, `@Serializable object`, enums, sealed-class polymorphism, lookup by `KClass`, generated `deserialize()`, `MissingFieldException` |
| `tests/json` | `DotKtX.Serialization.Json` referenced as a separate assembly: encode/decode of data classes, collections, maps, enums, sealed and open polymorphism, `@JsonClassDiscriminator`, `@JsonNames`, generic classes, value classes, custom and contextual serializers, `JsonTransformingSerializer`, `JsonContentPolymorphicSerializer`, the `JsonElement` tree, `Json { }` configuration, and error reporting |
| `tests/reified-serializer` | `serializer<T>()` for a class and for `List<User?>` |

Formats other than JSON (CBOR, ProtoBuf, Properties, HOCON) are not ported.

## Compiler plugin

| JAR | Source | Purpose |
|---|---|---|
| `kotlin-serialization-compiler-plugin-embeddable-2.4.21.jar` | Maven Central, SHA-256 pinned in `eng/SerializationCompilerPlugin.targets` | Upstream plugin; must match the Kotlin compiler embedded in DotKt.Toolchain (2.4.21) |

Licensing of the bundled JAR and ported sources is listed in `THIRD-PARTY-NOTICES.md` (packed with
`LICENSE.txt` and `NOTICE.txt`). Update it whenever a bundled component or its version changes.

## Source changes from upstream

Sources come from `Kotlin/kotlinx.serialization` tag **v1.13.0** (`0cd830bb`).

- Core: `core/commonMain`, unmodified. `clrMain` provides the CLR actuals (`internal/Platform.kt`),
  derived from the Native and JVM ones.
- Json: `formats/json/commonMain`. DotKt prints Boolean, Double and Float values with .NET spelling
  (`True`, `4`, `1E+21`), so the encoder writes them with Kotlin's spelling instead of `toString()`:
  `internal/Composers.kt`, `internal/StreamingJsonEncoder.kt` and `JsonElement.kt` call `toKotlinText()`
  (7 changed lines; each file's header notes the change), declared in the added
  `internal/PrimitiveText.kt`. `clrMain` provides the CLR actuals
  (`PrimitiveText.kt`, `StringJsonWriter.kt`, `CharArrayPool.kt`, `createMapForCache.kt`,
  `FormatLanguage.kt`, `JsonSchemaCache.kt`).

## Layout

```text
src/DotKtX.Serialization.Core/
  DotKtX.Serialization.Core.ktproj
  commonMain/kotlin/kotlinx/serialization/   upstream core sources
  clrMain/kotlin/kotlinx/serialization/      CLR platform implementation
  build/DotKtX.Serialization.Core.props      packed as buildTransitive/; registers the plugin
src/DotKtX.Serialization.Json/
  DotKtX.Serialization.Json.ktproj
  commonMain/kotlin/kotlinx/serialization/   upstream formats/json sources
  clrMain/kotlin/kotlinx/serialization/      CLR platform implementation
eng/
  SerializationCompilerPlugin.targets        plugin download and registration for this repo
tests/plugin-smoke/, tests/json/, tests/reified-serializer/
                                             functional tests, each with expected.txt
tests/package-smoke/                         tests/json against the packed libraries
scripts/                                     build.sh, verify.sh, pack.sh, verify-packages.sh
upstream/                                    optional reference clone, not needed to build or pack
```

## Build, verify and pack

Requires .NET SDK 10 or 11, Java 21+ on `PATH`, and network access to Maven
Central for the first build.

```bash
bash scripts/build.sh            # Core and Json
bash scripts/verify.sh           # functional tests
bash scripts/pack.sh             # both packages
bash scripts/verify-packages.sh  # tests/json against the packages, restored into a fresh cache
```

DLLs are written to `artifacts/bin/<project>/Release/net10.0/`, packages to `artifacts/packages/`.
