import kotlinx.serialization.*

@Serializable
data class User(val name: String)

fun main() {
    println(serializer<User>().descriptor.serialName)
    println(serializer<List<User?>>().descriptor.serialName)
}
