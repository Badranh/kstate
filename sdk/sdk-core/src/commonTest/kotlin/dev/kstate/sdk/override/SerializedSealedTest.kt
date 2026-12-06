package dev.kstate.sdk.override

import dev.kstate.core.protocol.Encoding
import dev.kstate.sdk.encoding.StateEncoder
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

/** States with a serializer, whose sealed cases may have a field called `type` of their own. */
class SerializedSealedTest {
    @Serializable
    sealed interface Notice {
        @Serializable
        data class Banner(
            val type: String,
            val text: String,
        ) : Notice

        @Serializable
        data object Quiet : Notice
    }

    @Serializable
    data class Screen(
        val notice: Notice,
    )

    private val encoder = StateEncoder.serializerOrAuto(Screen.serializer())
    private val decoder = StateDecoder.serializer(Screen.serializer())

    @Test
    fun aCaseWithItsOwnTypeFieldIsSentThroughItsSerializer() {
        val encoded = encoder.encode(Screen(Notice.Banner(type = "warning", text = "Low balance")))

        assertEquals(Encoding.SERIALIZER, encoded.encoding)
    }

    @Test
    fun aCaseWithItsOwnTypeFieldIsWrittenBack() {
        val screen = Screen(Notice.Banner(type = "warning", text = "Low balance"))

        assertEquals(screen, decoder.decode(encoder.encode(screen).json))
    }

    @Test
    fun theSchemasTagPicksTheCase() {
        val variants =
            StateSchema
                .of(Screen.serializer().descriptor)
                .jsonObject
                .getValue("fields")
                .jsonArray[0]
                .jsonObject
                .getValue("schema")
                .jsonObject
                .getValue("variants")
                .jsonArray
                .map { it.jsonObject }
        val banner = variants.first { it.getValue("name") == JsonPrimitive("Banner") }
        val edited =
            JsonObject(
                banner.getValue("tag").jsonObject +
                    mapOf("type" to JsonPrimitive("info"), "text" to JsonPrimitive("Hi")),
            )

        assertEquals(Screen(Notice.Banner("info", "Hi")), decoder.decode(JsonObject(mapOf("notice" to edited))))
    }
}
