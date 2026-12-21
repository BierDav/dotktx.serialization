# Third-Party Notices

DotKtX.Serialization contains or redistributes the following third-party components.
The full text of the Apache License 2.0 is in `LICENSE.txt`; the upstream kotlinx.serialization
NOTICE is reproduced in `NOTICE.txt`. Both files are included in each NuGet package (`DotKtX.Serialization.Core`, `DotKtX.Serialization.Json`).

| Component | Version | Form in this package | License | Origin |
|---|---|---|---|---|
| kotlinx.serialization (core) | 1.13.0 (`0cd830bb`) | Kotlin sources, ported **unmodified** (see README "Source changes from upstream"), compiled into `DotKtX.Serialization.Core.dll` | Apache-2.0 | Copyright 2017-2019 JetBrains s.r.o and respective authors and developers — https://github.com/Kotlin/kotlinx.serialization |
| kotlinx.serialization (formats/json) | 1.13.0 (`0cd830bb`) | Kotlin sources, ported with the **modifications** listed in README "Source changes from upstream" (three files changed), compiled into `DotKtX.Serialization.Json.dll` | Apache-2.0 | Copyright 2017-2019 JetBrains s.r.o and respective authors and developers — https://github.com/Kotlin/kotlinx.serialization |
| Kotlin serialization compiler plugin (`org.jetbrains.kotlin:kotlin-serialization-compiler-plugin-embeddable`) | 2.4.21 | **Unmodified** JAR, `tools/kotlin-serialization-compiler-plugin-embeddable-2.4.21.jar` (SHA-256 `63B381018A7D45221795D18301150FB80A1D00F30AAE7BE0550AB86F9DDD0CE8`); used only at build time, not part of application output | Apache-2.0 | Copyright 2010-2020 JetBrains s.r.o. and Kotlin Programming Language contributors — https://github.com/JetBrains/kotlin (`plugins/kotlinx-serialization`), obtained from Maven Central |

## Components authored in this repository

| Component | Form | License |
|---|---|---|
| CLR actuals (`src/DotKtX.Serialization.Core/clrMain`, `src/DotKtX.Serialization.Json/clrMain`) | Sources compiled into the DLLs | Apache-2.0 |
| `PrimitiveText.kt` (`src/DotKtX.Serialization.Json/commonMain`) | Source compiled into `DotKtX.Serialization.Json.dll` | Apache-2.0 |

The Apache License 2.0 grants no trademark rights. "Kotlin" and "JetBrains" are trademarks of
JetBrains s.r.o.; these packages are not affiliated with or endorsed by JetBrains.
