package kotlinx.serialization.json

import kotlinx.serialization.json.internal.*
import System.Runtime.CompilerServices.ConditionalWeakTable

private val jsonToCache = ConditionalWeakTable<Json, DescriptorSchemaCache>()

internal actual val Json.schemaCache: DescriptorSchemaCache
    get() = jsonToCache.GetValue(this) { DescriptorSchemaCache() }
