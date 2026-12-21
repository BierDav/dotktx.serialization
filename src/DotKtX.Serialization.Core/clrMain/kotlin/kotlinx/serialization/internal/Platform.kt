/*
 * Copyright 2017-2022 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license.
 * CLR actuals for DotKtX.Serialization, derived from the upstream JVM and Native implementations.
 */

package kotlinx.serialization.internal

import kotlinx.serialization.*
import kotlinx.serialization.builtins.*
import kotlin.reflect.*
import kotlin.reflect.full.companionObjectInstance
import kotlin.reflect.full.isInterface as declaresInterface
import kotlin.time.*
import kotlin.uuid.*
import System.Reflection.BindingFlags
import System.Type

@Suppress("NOTHING_TO_INLINE")
internal actual inline fun <T> Array<T>.getChecked(index: Int): T {
    return get(index)
}

@Suppress("NOTHING_TO_INLINE")
internal actual inline fun BooleanArray.getChecked(index: Int): Boolean {
    return get(index)
}

internal actual fun KClass<*>.platformSpecificSerializerNotRegistered(): Nothing {
    throw SerializationException(
        notRegisteredMessage() +
            "To get interface serializer on Kotlin/CLR, use PolymorphicSerializer() constructor function.\n"
    )
}

// Locate plugin-generated serializers the way the JVM does: `Companion.serializer(...)` first, then a
// serializable `object`'s own `serializer()`. The companion comes from Kotlin reflection, because the
// System.Type token of a generic class is the storage of its star projection, not the class itself.

@Suppress("UNCHECKED_CAST")
internal actual fun <T : Any> KClass<T>.constructSerializerForGivenTypeArgs(vararg args: KSerializer<Any?>): KSerializer<T>? {
    companionObjectInstance?.let { companion ->
        invokeSerializer(companion, args)?.let { return it as KSerializer<T> }
    }
    val instance = staticValue(this as Type, "INSTANCE")
    if (instance != null && args.isEmpty()) {
        invokeSerializer(instance, args)?.let { return it as KSerializer<T> }
    }
    return null
}

private fun staticValue(type: Type, name: String): Any? {
    val flags = BindingFlags.Static or BindingFlags.Public or BindingFlags.NonPublic or BindingFlags.DeclaredOnly
    type.GetField(name, flags)?.let { return it.GetValue(null) }
    type.GetProperty(name, flags)?.let { return it.GetValue(null) }
    return null
}

private fun invokeSerializer(receiver: Any, args: Array<out KSerializer<Any?>>): Any? {
    val flags = BindingFlags.Instance or BindingFlags.Public or BindingFlags.NonPublic
    val receiverType = (receiver as System.Object).GetType()
    for (method in receiverType.GetMethods(flags)) {
        if (method.Name != "serializer" || method.GetParameters().size != args.size) continue
        // A generic class's factory is a generic CLR method whose type parameters do not map one-to-one to
        // the Kotlin ones. The type arguments are unknown here (only serializers arrive), so every one is Object.
        val callable = if (method.IsGenericMethodDefinition) {
            method.MakeGenericMethod(*Array<Type>(method.GetGenericArguments().size) { Any::class as Type })
        } else method
        return callable.Invoke(receiver, Array<Any?>(args.size) { args[it] })
    }
    return null
}

internal actual fun <T : Any> KClass<T>.compiledSerializerImpl(): KSerializer<T>? =
    this.constructSerializerForGivenTypeArgs()

internal actual fun <T: Any> KClass<T>.isInterface(): Boolean = declaresInterface

internal actual fun <T> createCache(factory: (KClass<*>) -> KSerializer<T>?): SerializerCache<T> {
    return object: SerializerCache<T> {
        override fun get(key: KClass<Any>): KSerializer<T>? {
            return factory(key)
        }
    }
}

internal actual fun <T> createParametrizedCache(factory: (KClass<Any>, List<KType>) -> KSerializer<T>?): ParametrizedSerializerCache<T> {
    return object: ParametrizedSerializerCache<T> {
        override fun get(key: KClass<Any>, types: List<KType>): Result<KSerializer<T>?> {
            return kotlin.runCatching { factory(key, types) }
        }
    }
}

internal actual fun <T : Any, E : T?> ArrayList<E>.toNativeArrayImpl(eClass: KClass<T>): Array<E> {
    val result = arrayOfAnyNulls<E>(size)
    var index = 0
    for (element in this) result[index++] = element
    @Suppress("USELESS_CAST")
    return result as Array<E>
}

@Suppress("UNCHECKED_CAST")
private fun <T> arrayOfAnyNulls(size: Int): Array<T> = arrayOfNulls<Any>(size) as Array<T>

internal actual fun isReferenceArray(rootClass: KClass<Any>): Boolean = rootClass == Array::class

@OptIn(ExperimentalUnsignedTypes::class)
internal actual fun initBuiltins(): Map<KClass<*>, KSerializer<*>> = mapOf(
    String::class to String.serializer(),
    Char::class to Char.serializer(),
    CharArray::class to CharArraySerializer(),
    Double::class to Double.serializer(),
    DoubleArray::class to DoubleArraySerializer(),
    Float::class to Float.serializer(),
    FloatArray::class to FloatArraySerializer(),
    Long::class to Long.serializer(),
    LongArray::class to LongArraySerializer(),
    ULong::class to ULong.serializer(),
    ULongArray::class to ULongArraySerializer(),
    Int::class to Int.serializer(),
    IntArray::class to IntArraySerializer(),
    UInt::class to UInt.serializer(),
    UIntArray::class to UIntArraySerializer(),
    Short::class to Short.serializer(),
    ShortArray::class to ShortArraySerializer(),
    UShort::class to UShort.serializer(),
    UShortArray::class to UShortArraySerializer(),
    Byte::class to Byte.serializer(),
    ByteArray::class to ByteArraySerializer(),
    UByte::class to UByte.serializer(),
    UByteArray::class to UByteArraySerializer(),
    Boolean::class to Boolean.serializer(),
    BooleanArray::class to BooleanArraySerializer(),
    Unit::class to Unit.serializer(),
    Nothing::class to NothingSerializer(),
    Duration::class to Duration.serializer(),
    Instant::class to Instant.serializer(),
    Uuid::class to Uuid.serializer()
)

internal actual fun estimateCapacityForHashMap(requiredCapacity: Int): Int = requiredCapacity
