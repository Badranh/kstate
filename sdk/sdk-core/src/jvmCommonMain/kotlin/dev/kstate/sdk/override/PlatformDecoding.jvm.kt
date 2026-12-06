package dev.kstate.sdk.override

import kotlinx.serialization.json.JsonElement
import kotlin.reflect.KClass
import kotlin.reflect.full.starProjectedType

internal actual fun <T> platformDecoder(prototype: T): StateDecoder<T>? =
    prototype?.let { sample ->
        // kotlin-reflect is slow the first time: resolve the type only when decoding, on the SDK dispatcher.
        @Suppress("UNCHECKED_CAST")
        StateDecoder { json ->
            ReflectionDecoder.decode(json, sample::class.stateType().starProjectedType, path = "") as T
        }
    }

internal actual fun platformSchema(prototype: Any?): JsonElement? =
    prototype?.let { ReflectionSchema.of(it::class.stateType()) }

/**
 * The type a state can take, from its first value: the outermost sealed type that value is a case
 * of (`ScreenState` for `Loading`), else the value's own class. The first value is often one case,
 * and every other case must still decode and show in the editor.
 */
internal fun KClass<*>.stateType(): KClass<*> =
    supertypes
        .mapNotNull { it.classifier as? KClass<*> }
        .firstOrNull { it.isSealed }
        ?.stateType() ?: this
