import kotlinx.serialization.*
import kotlinx.serialization.builtins.*
import kotlinx.serialization.descriptors.*
import kotlinx.serialization.encoding.*
import kotlinx.serialization.modules.*

@Serializable
data class Address(val city: String, val zip: Int = 0)

@Serializable
data class User(
    val name: String,
    val age: Int,
    @SerialName("mail") val email: String? = null,
    val tags: List<String> = emptyList(),
    val address: Address,
)

@Serializable
enum class Color { RED, @SerialName("verde") GREEN }

@Serializable
data class Paint(val color: Color, val name: String? = null)

@Serializable
sealed class Shape {
    @Serializable @SerialName("circle") data class Circle(val r: Double) : Shape()
    @Serializable @SerialName("rect") data class Rect(val w: Int, val h: Int) : Shape()
}

@Serializable
object Marker

@Serializable
data class Box<T>(val value: T)

/** A minimal text format: writes `name=value` pairs and nested `{…}` / `[…]` without a parser. */
class TextEncoder(private val out: StringBuilder = StringBuilder()) : AbstractEncoder() {
    override val serializersModule: SerializersModule = EmptySerializersModule()
    private val firsts = ArrayList<Boolean>()
    private var pendingName: String? = null

    override fun encodeElement(descriptor: SerialDescriptor, index: Int): Boolean {
        sep()
        if (descriptor.kind is StructureKind.CLASS || descriptor.kind is PolymorphicKind || descriptor.kind is StructureKind.OBJECT)
            out.append(descriptor.getElementName(index)).append('=')
        return true
    }
    private fun sep() {
        if (firsts.isEmpty()) return
        if (firsts.last()) firsts[firsts.size - 1] = false else out.append(',')
    }
    override fun beginStructure(descriptor: SerialDescriptor): CompositeEncoder {
        out.append(if (descriptor.kind is StructureKind.LIST) '[' else '{')
        firsts.add(true)
        return this
    }
    override fun endStructure(descriptor: SerialDescriptor) {
        firsts.removeAt(firsts.size - 1)
        out.append(if (descriptor.kind is StructureKind.LIST) ']' else '}')
    }
    override fun encodeValue(value: Any) { out.append(value.toString()) }
    override fun encodeString(value: String) { out.append('"').append(value).append('"') }
    override fun encodeNull() { out.append("null") }
    override fun encodeEnum(enumDescriptor: SerialDescriptor, index: Int) { out.append(enumDescriptor.getElementName(index)) }
    override fun toString() = out.toString()
}

fun <T> encode(serializer: SerializationStrategy<T>, value: T): String =
    TextEncoder().also { it.encodeSerializableValue(serializer, value) }.toString()

/** Decodes from a flat list of values in declaration order (exercises generated deserialize()). */
class ListDecoder(private val values: ArrayDeque<Any?>) : AbstractDecoder() {
    override val serializersModule: SerializersModule = EmptySerializersModule()
    private var index = 0
    private var size = 0
    override fun decodeSequentially() = true
    override fun decodeElementIndex(descriptor: SerialDescriptor): Int = if (index < size) index++ else CompositeDecoder.DECODE_DONE
    override fun beginStructure(descriptor: SerialDescriptor): CompositeDecoder =
        ListDecoder(values).also { it.size = if (descriptor.kind is StructureKind.LIST) values.removeFirst() as Int else descriptor.elementsCount }
    override fun decodeCollectionSize(descriptor: SerialDescriptor): Int = size
    override fun decodeValue(): Any = values.removeFirst()!!
    override fun decodeNotNullMark(): Boolean = values.first() != null
    override fun decodeNull(): Nothing? { values.removeFirst(); return null }
    override fun decodeEnum(enumDescriptor: SerialDescriptor): Int = values.removeFirst() as Int
}

fun check(label: String, actual: Any?, expected: Any?) {
    if (actual != expected) error("$label: expected <$expected> but was <$actual>")
    // List.toString() renders the CLR type name on DotKt (tmyt/dotkt#1201), so render lists explicitly.
    println("$label: " + if (actual is List<*>) actual.joinToString(prefix = "[", postfix = "]") else actual.toString())
}

fun main() {
    val user = User("Ann", 30, tags = listOf("a", "b"), address = Address("Tokyo", 100))
    check("descriptor", User.serializer().descriptor.serialName, "User")
    check("elements", (0 until User.serializer().descriptor.elementsCount).map { User.serializer().descriptor.getElementName(it) },
        listOf("name", "age", "mail", "tags", "address"))
    check("optional", User.serializer().descriptor.isElementOptional(2), true)
    check("encode", encode(User.serializer(), user), "{name=\"Ann\",age=30,mail=null,tags=[\"a\",\"b\"],address={city=\"Tokyo\",zip=100}}")
    check("generic", encode(Box.serializer(Int.serializer()), Box(7)), "{value=7}")
    check("object", Marker.serializer().descriptor.serialName, "Marker")
    check("sealed", encode(Shape.serializer(), Shape.Rect(2, 3)), "{type=\"rect\",value={w=2,h=3}}")
    check("enum descriptor", Color.serializer().descriptor.getElementName(1), "verde")
    check("enum", encode(Paint.serializer(), Paint(Color.GREEN)), "{color=verde,name=null}")
    // serializer<T>() is blocked by a DotKt issue; see tests/blocked/.
    check("lookup by KClass", User::class.serializer().descriptor.serialName, "User")

    val decoded = User.serializer().deserialize(ListDecoder(ArrayDeque(listOf<Any?>("Bob", 41, null, 1, "x", "Osaka", 5))))
    check("decode", decoded, User("Bob", 41, null, listOf("x"), Address("Osaka", 5)))
    check("decode enum", Paint.serializer().deserialize(ListDecoder(ArrayDeque(listOf<Any?>(1, null)))), Paint(Color.GREEN))
    try {
        Address.serializer().deserialize(object : AbstractDecoder() {
            override val serializersModule = EmptySerializersModule()
            override fun decodeElementIndex(descriptor: SerialDescriptor) = CompositeDecoder.DECODE_DONE
        })
        error("no exception")
    } catch (e: MissingFieldException) {
        check("missing field", e.missingFields, listOf("city"))
    }
    println("OK")
}
