package dev.kstate.feature.inspector.domain

import dev.kstate.core.model.CommandOutcome
import kotlinx.serialization.json.JsonElement

/**
 * Which state an edit is made against. While nothing has been typed it follows the app; once
 * something has, it stays where the edit began, so a busy app can't wipe what is being typed.
 */
internal object EditBase {
    fun next(
        base: JsonElement,
        live: JsonElement,
        touched: Boolean,
    ): JsonElement = if (touched) base else live

    /**
     * Once the app took the edit, the edit is done: what it shows now is the edit (or what it made
     * of it), not the app moving on, so the editor starts again from it. Anything else keeps what
     * was typed.
     */
    fun afterSend(
        base: JsonElement,
        live: JsonElement,
        outcome: CommandOutcome,
    ): JsonElement = if (outcome == CommandOutcome.Ok) live else base

    /** The app has moved on since the edit began. */
    fun behind(
        base: JsonElement,
        live: JsonElement,
    ): Boolean = base != live
}
