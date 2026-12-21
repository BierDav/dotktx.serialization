import kotlinx.serialization.*
import kotlinx.serialization.builtins.*
import kotlinx.serialization.descriptors.*
import kotlinx.serialization.encoding.*
import kotlinx.serialization.json.*
import kotlinx.serialization.modules.*

@Serializable
data class Address(val city: String, val zip: Int = 0)

@Serializable
data class User(
    val name: String,
    val age: Int,
    @SerialName("mail") val email: String? = null,
    val tags: List<String> = emptyList(),
    val address: Address? = null,
)

@Serializable
enum class Color { RED, @SerialName("verde") GREEN }

@Serializable
sealed class Shape {
    @Serializable @SerialName("circle") data class Circle(val r: Double) : Shape()
    @Serializable @SerialName("rect") data class Rect(val w: Int, val h: Int) : Shape()
}

@Serializable
@JsonClassDiscriminator("kind")
sealed interface Animal {
    @Serializable @SerialName("cat") data class Cat(val lives: Int) : Animal
    @Serializable @SerialName("dog") data class Dog(val good: Boolean) : Animal
}

@Serializable
data class Box<T>(val value: T)

@Serializable
data class Numbers(val l: Long, val d: Double, val f: Float, val b: Byte, val s: Short, val c: Char, val bool: Boolean)

@Serializable
data class WithMap(val m: Map<String, Int>, val nested: Map<Int, List<String>>)

@Serializable
data class WithNames(@JsonNames("user_name", "login") val name: String)

@Serializable
data class WithTransient(val a: Int, @Transient val b: Int = 42)

@Serializable
@JvmInline
value class Id(val raw: String)

@Serializable
data class WithId(val id: Id)

@Serializable
object Singleton

@Serializable(with = ColorAsIntSerializer::class)
data class Rgb(val r: Int, val g: Int, val b: Int)

object ColorAsIntSerializer : KSerializer<Rgb> {
    override val descriptor = PrimitiveSerialDescriptor("Rgb", PrimitiveKind.INT)
    override fun serialize(encoder: Encoder, value: Rgb) = encoder.encodeInt((value.r shl 16) or (value.g shl 8) or value.b)
    override fun deserialize(decoder: Decoder): Rgb {
        val v = decoder.decodeInt()
        return Rgb(v shr 16 and 0xFF, v shr 8 and 0xFF, v and 0xFF)
    }
}

class Instant(val epoch: Long)
object InstantSerializer : KSerializer<Instant> {
    override val descriptor = PrimitiveSerialDescriptor("Instant", PrimitiveKind.LONG)
    override fun serialize(encoder: Encoder, value: Instant) = encoder.encodeLong(value.epoch)
    override fun deserialize(decoder: Decoder) = Instant(decoder.decodeLong())
}

@Serializable
data class Event(@Contextual val at: Instant)

object UnwrappingList : JsonTransformingSerializer<List<String>>(ListSerializer(String.serializer())) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
        if (element !is JsonArray) JsonArray(listOf(element)) else element
}

@Serializable
data class Tagged(@Serializable(with = UnwrappingList::class) val tags: List<String>)

@Serializable
sealed class Payment {
    @Serializable data class Card(val number: String) : Payment()
    @Serializable data class Cash(val amount: Int) : Payment()
}

object PaymentSelector : JsonContentPolymorphicSerializer<Payment>(Payment::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<Payment> =
        if ("number" in element.jsonObject) Payment.Card.serializer() else Payment.Cash.serializer()
}

interface Plugin
@Serializable @SerialName("p1") data class P1(val x: Int) : Plugin

var failures = 0

fun check(name: String, expected: String, block: () -> Any?) {
    val actual = try {
        block().toString()
    } catch (e: Throwable) {
        "EXCEPTION ${e::class.simpleName}: ${e.message?.take(200)}"
    }
    if (actual == expected) println("PASS $name")
    else { failures++; println("FAIL $name\n     expected [$expected]\n     actual   [$actual]") }
}

fun main() {
    val user = User("Ann", 30, tags = listOf("a", "b"), address = Address("Tokyo", 100))
    val userJson = """{"name":"Ann","age":30,"tags":["a","b"],"address":{"city":"Tokyo","zip":100}}"""

    check("encode data class", userJson) { Json.encodeToString(User.serializer(), user) }
    check("decode data class", user.toString()) { Json.decodeFromString(User.serializer(), userJson) }
    check("reified encodeToString", userJson) { Json.encodeToString(user) }
    check("reified decodeFromString", user.toString()) { Json.decodeFromString<User>(userJson) }
    check("list of objects", """[{"city":"A"},{"city":"B","zip":2}]""") {
        Json.encodeToString(listOf(Address("A"), Address("B", 2)))
    }
    check("decode list", "[Address(city=A, zip=0)]") { Json.decodeFromString<List<Address>>("""[{"city":"A"}]""") }
    check("nullable null", """{"name":"x","age":1}""") {
        Json { explicitNulls = true; encodeDefaults = false }.encodeToString(User("x", 1, email = null).copy(email = null)).let {
            Json { explicitNulls = true }.encodeToString(User.serializer(), User("x", 1, email = null))
        }
    }
    check("encodeDefaults", """{"city":"A","zip":0}""") { Json { encodeDefaults = true }.encodeToString(Address("A")) }
    check("omit defaults", """{"city":"A"}""") { Json.encodeToString(Address("A")) }
    check("enum", "\"verde\"") { Json.encodeToString(Color.GREEN) }
    check("decode enum", "GREEN") { Json.decodeFromString<Color>("\"verde\"") }
    check("sealed class", """{"type":"rect","w":2,"h":3}""") { Json.encodeToString<Shape>(Shape.Rect(2, 3)) }
    check("decode sealed class", "Circle(r=1.5)") { Json.decodeFromString<Shape>("""{"type":"circle","r":1.5}""") }
    check("JsonClassDiscriminator", """{"kind":"cat","lives":9}""") { Json.encodeToString<Animal>(Animal.Cat(9)) }
    check("decode JsonClassDiscriminator", "Dog(good=True)") { Json.decodeFromString<Animal>("""{"kind":"dog","good":true}""") }
    check("classDiscriminator config", """{"#t":"circle","r":2.0}""") { Json { classDiscriminator = "#t" }.encodeToString<Shape>(Shape.Circle(2.0)) }
    check("generic class", """{"value":7}""") { Json.encodeToString(Box(7)) }
    check("generic nested", """{"value":{"value":"x"}}""") { Json.encodeToString(Box(Box("x"))) }
    check("decode generic", "Box(value=[1, 2])") { Json.decodeFromString<Box<List<Int>>>("""{"value":[1,2]}""") }
    check("numbers", """{"l":9007199254740993,"d":1.5,"f":2.5,"b":-1,"s":300,"c":"z","bool":true}""") {
        Json.encodeToString(Numbers(9007199254740993L, 1.5, 2.5f, -1, 300, 'z', true))
    }
    check("decode numbers", "Numbers(l=9007199254740993, d=1.5, f=2.5, b=-1, s=300, c=z, bool=True)") {
        Json.decodeFromString<Numbers>("""{"l":9007199254740993,"d":1.5,"f":2.5,"b":-1,"s":300,"c":"z","bool":true}""")
    }
    check("maps", """{"m":{"a":1},"nested":{"1":["x"]}}""") { Json.encodeToString(WithMap(mapOf("a" to 1), mapOf(1 to listOf("x")))) }
    check("decode maps", "WithMap(m={a=1}, nested={1=[x]})") { Json.decodeFromString<WithMap>("""{"m":{"a":1},"nested":{"1":["x"]}}""") }
    check("string escaping", "\"q\\\"\\\\\\n\\u0001é\"") { Json.encodeToString("q\"\\\n\u0001é") }
    check("decode escaping", "q\"\\\n\u0001é") { Json.decodeFromString<String>("\"q\\\"\\\\\\n\\u0001\\u00e9\"") }
    check("ignoreUnknownKeys", "Address(city=A, zip=0)") { Json { ignoreUnknownKeys = true }.decodeFromString<Address>("""{"city":"A","extra":1}""") }
    check("unknown key error", "SerializationException") {
        try { Json.decodeFromString<Address>("""{"city":"A","extra":1}"""); "no error" } catch (e: SerializationException) { "SerializationException" }
    }
    check("missing field error", "MissingFieldException") {
        try { Json.decodeFromString<Address>("""{"zip":1}"""); "no error" } catch (e: MissingFieldException) { "MissingFieldException" }
    }
    check("isLenient", "Address(city=A, zip=1)") { Json { isLenient = true }.decodeFromString<Address>("""{city:A,zip:1}""") }
    check("coerceInputValues", "Address(city=A, zip=0)") { Json { coerceInputValues = true }.decodeFromString<Address>("""{"city":"A","zip":null}""") }
    check("prettyPrint", "{\n    \"city\": \"A\",\n    \"zip\": 1\n}") { Json { prettyPrint = true }.encodeToString(Address("A", 1)) }
    check("JsonNames", "WithNames(name=bob)") { Json.decodeFromString<WithNames>("""{"login":"bob"}""") }
    check("Transient", """{"a":1}""") { Json.encodeToString(WithTransient(1, 5)) }
    check("value class", """{"id":"abc"}""") { Json.encodeToString(WithId(Id("abc"))) }
    check("decode value class", "WithId(id=Id(raw=abc))") { Json.decodeFromString<WithId>("""{"id":"abc"}""") }
    check("object", "{}") { Json.encodeToString(Singleton) }
    check("custom serializer", "66052") { Json.encodeToString(Rgb(1, 2, 3)).let { Json.encodeToString(Rgb(0x01, 0x02, 0x04)) } }
    check("decode custom serializer", "Rgb(r=1, g=2, b=4)") { Json.decodeFromString<Rgb>("66052") }
    check("contextual", """{"at":5}""") {
        Json { serializersModule = SerializersModule { contextual(InstantSerializer) } }.encodeToString(Event(Instant(5)))
    }
    check("open polymorphism", """{"type":"p1","x":3}""") {
        val module = SerializersModule { polymorphic(Plugin::class) { subclass(P1::class) } }
        Json { serializersModule = module }.encodeToString<Plugin>(P1(3))
    }
    check("decode open polymorphism", "P1(x=3)") {
        val module = SerializersModule { polymorphic(Plugin::class) { subclass(P1::class) } }
        Json { serializersModule = module }.decodeFromString<Plugin>("""{"type":"p1","x":3}""")
    }
    check("JsonTransformingSerializer", "Tagged(tags=[solo])") { Json.decodeFromString<Tagged>("""{"tags":"solo"}""") }
    check("JsonContentPolymorphicSerializer", "Card(number=42)") { Json.decodeFromString(PaymentSelector, """{"number":"42"}""") }
    check("parseToJsonElement", "Tokyo") { Json.parseToJsonElement(userJson).jsonObject["address"]!!.jsonObject["city"]!!.jsonPrimitive.content }
    check("JsonElement int", "30") { Json.parseToJsonElement(userJson).jsonObject["age"]!!.jsonPrimitive.int }
    check("buildJsonObject", """{"a":1,"b":[true,null],"c":{"d":"e"}}""") {
        buildJsonObject {
            put("a", 1)
            putJsonArray("b") { add(true); add(JsonNull) }
            putJsonObject("c") { put("d", "e") }
        }.toString()
    }
    check("encodeToJsonElement", """{"city":"A","zip":1}""") { Json.encodeToJsonElement(Address("A", 1)).toString() }
    check("decodeFromJsonElement", "Address(city=B, zip=2)") {
        Json.decodeFromJsonElement<Address>(buildJsonObject { put("city", "B"); put("zip", 2) })
    }
    check("serializer<List<User?>>", "kotlin.collections.ArrayList") { serializer<List<User?>>().descriptor.serialName }
    check("malformed input", "SerializationException") {
        try { Json.decodeFromString<Address>("""{"city":"""); "no error" } catch (e: SerializationException) { "SerializationException" }
    }
    check("double spelling", "[2.0,1.5,-0.0,0.0,0.1,100.0,1.0E7,1.234E7,0.001,1.0E-4,1.0E21,1.0E-7,1.23456789E8,1.7976931348623157E308,-2.5]") {
        Json.encodeToString(listOf(2.0, 1.5, -0.0, 0.0, 0.1, 100.0, 1e7, 1.234e7, 1e-3, 1e-4, 1e21, 1e-7, 123456789.0, Double.MAX_VALUE, -2.5))
    }
    check("float spelling", "[2.5,2.0,0.1,1.0E10,1.0E-5,3.4028235E38]") { Json.encodeToString(listOf(2.5f, 2.0f, 0.1f, 1e10f, 1e-5f, Float.MAX_VALUE)) }
    check("special floats", "[NaN,Infinity,-Infinity]") {
        Json { allowSpecialFloatingPointValues = true }.encodeToString(listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY))
    }
    check("decode special floats", "3") {
        Json { allowSpecialFloatingPointValues = true }.decodeFromString<List<Double>>("[NaN,Infinity,-Infinity]").size
    }
    check("boolean map key", """{"true":1,"false":2}""") { Json.encodeToString(mapOf(true to 1, false to 2)) }
    check("double map key", """{"1.5":"a","2.0":"b"}""") { Json.encodeToString(mapOf(1.5 to "a", 2.0 to "b")) }
    check("JsonPrimitive(true).content", "true") { JsonPrimitive(true).content }
    check("JsonPrimitive(true).boolean", "yes") { if (JsonPrimitive(true).boolean) "yes" else "no" }
    check("JsonPrimitive(2.0)", "2.0") { JsonPrimitive(2.0).toString() }
    check("tree encode", """{"l":1,"d":2.0,"f":2.5,"b":-1,"s":300,"c":"z","bool":false}""") {
        Json.encodeToJsonElement(Numbers(1, 2.0, 2.5f, -1, 300, 'z', false)).toString()
    }
    check("decode double roundtrip", "1.0E21|2.0") {
        Json.decodeFromString<List<Double>>(Json.encodeToString(listOf(1e21, 2.0))).let { Json.encodeToString(it[0]) + "|" + Json.encodeToString(it[1]) }
    }
    println(if (failures == 0) "ALL PASS" else "FAILURES $failures")
}
