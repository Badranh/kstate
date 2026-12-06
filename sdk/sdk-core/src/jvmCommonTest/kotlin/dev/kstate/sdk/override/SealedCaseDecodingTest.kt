package dev.kstate.sdk.override

import dev.kstate.sdk.encoding.ReflectionStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Writing a sealed state as any of its cases, picked by `$type` or `$class`. */
class SealedCaseDecodingTest {
    sealed interface Screen {
        data object Loading : Screen

        data class Ready(
            val ids: List<Int>,
        ) : Screen
    }

    data class Holder(
        val screen: Screen,
    )

    /** Two leaves share the short name `Done`. */
    sealed interface Step {
        data object Review : Step

        sealed interface Payment : Step {
            data object Done : Payment
        }

        data class Done(
            val orderId: String,
        ) : Step
    }

    data class Flow(
        val step: Step,
    )

    sealed interface Shape

    /** Two cases named `Dot`, neither inside [Shape]. */
    class Circle {
        data object Dot : Shape
    }

    class Square {
        data object Dot : Shape
    }

    data class Drawing(
        val shape: Shape,
    )

    sealed interface ScreenState {
        data object Loading : ScreenState

        data class Content(
            val items: List<String>,
        ) : ScreenState

        data class Error(
            val message: String,
        ) : ScreenState
    }

    private fun <T : Any> roundTrip(value: T): T {
        val json = checkNotNull(ReflectionStrategy.tryEncode(value)).json
        return checkNotNull(platformDecoder(value)).decode(json)
    }

    private fun decodeFlow(step: String): Flow =
        checkNotNull(platformDecoder(Flow(Step.Review))).decode(Json.parseToJsonElement("""{"step":$step}"""))

    @Test
    fun aSealedCaseCanBePickedByItsTypeAlone() {
        val decoder = checkNotNull(platformDecoder(Holder(Screen.Loading)))

        val holder = decoder.decode(Json.parseToJsonElement("""{"screen":{"${'$'}type":"Ready","ids":[3]}}"""))

        assertEquals(Holder(Screen.Ready(listOf(3))), holder)
    }

    @Test
    fun anEditedTypeWinsOverTheClassItWasCopiedFrom() {
        val decoder = checkNotNull(platformDecoder(Holder(Screen.Loading)))
        val loading = Screen.Loading::class.qualifiedName

        val holder =
            decoder.decode(
                Json.parseToJsonElement("""{"screen":{"${'$'}type":"Ready","${'$'}class":"$loading","ids":[3]}}"""),
            )

        assertEquals(Holder(Screen.Ready(listOf(3))), holder)
    }

    @Test
    fun aTypeNestedDeeperInTheHierarchyIsFoundToo() {
        assertEquals(Flow(Step.Payment.Done), decodeFlow("""{"${'$'}type":"Payment.Done"}"""))
        assertEquals(Flow(Step.Review), decodeFlow("""{"${'$'}type":"Review"}"""))
    }

    @Test
    fun aClassThatAgreesWithTheTypePicksBetweenCasesSharingAName() {
        val nested = Step.Payment.Done::class.qualifiedName

        assertEquals(Flow(Step.Payment.Done), decodeFlow("""{"${'$'}type":"Done","${'$'}class":"$nested"}"""))
        assertEquals(Flow(Step.Payment.Done), roundTrip(Flow(Step.Payment.Done)))
    }

    @Test
    fun aSharedShortNameAloneMeansTheCaseDirectlyInside() {
        assertEquals(Flow(Step.Done("A1")), decodeFlow("""{"${'$'}type":"Done","orderId":"A1"}"""))
    }

    @Test
    fun aNameTwoUnrelatedCasesShareAsksForTheClass() {
        val decoder = checkNotNull(platformDecoder(Drawing(Circle.Dot)))

        val failure =
            assertFailsWith<IllegalArgumentException> {
                decoder.decode(Json.parseToJsonElement("""{"shape":{"${'$'}type":"Dot"}}"""))
            }

        assertEquals("/shape: Dot is more than one Shape; add ${'$'}class to pick one", failure.message)
    }

    @Test
    fun anUnknownTypeListsTheCases() {
        val failure = assertFailsWith<IllegalArgumentException> { decodeFlow("""{"${'$'}type":"Shipping"}""") }

        assertEquals("/step: Shipping is not a Step (Done, Payment.Done, Review)", failure.message)
    }

    @Test
    fun aSealedStateThatStartedLoadingCanBeWrittenAsContent() {
        val decoder = checkNotNull(platformDecoder<ScreenState>(ScreenState.Loading))
        val content = ScreenState.Content::class.qualifiedName

        val written =
            decoder.decode(
                Json.parseToJsonElement("""{"${'$'}type":"Content","${'$'}class":"$content","items":["a"]}"""),
            )

        assertEquals(ScreenState.Content(listOf("a")), written)
        assertEquals(
            ScreenState.Error("x"),
            decoder.decode(Json.parseToJsonElement("""{"${'$'}type":"Error","message":"x"}""")),
        )
    }

    @Test
    fun aSealedStateThatStartedLoadingIsDescribedWithEveryCase() {
        val schema = checkNotNull(platformSchema(ScreenState.Loading)).jsonObject

        assertEquals("SEALED", schema.getValue("kind").jsonPrimitive.content)
        assertEquals(
            setOf("Loading", "Content", "Error"),
            schema
                .getValue("variants")
                .jsonArray
                .map {
                    it.jsonObject
                        .getValue("name")
                        .jsonPrimitive.content
                }.toSet(),
        )
    }
}
