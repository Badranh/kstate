package dev.kstate.sdk.override

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.reflect.KClass

/** Which class a JSON object decodes to: the declared one, or a sealed type's case by its tags. */
internal object SealedCases {
    private const val TYPE = "\$type"
    private const val CLASS = "\$class"

    /**
     * A sealed type's case. `$class`, the qualified name the encoder wrote, is used while it agrees
     * with `$type`. Once someone edits `$type` it decides: a name from the sealed type down
     * (`Done`, `Payment.Done`), else a short name only one case has.
     */
    fun concreteClass(
        json: JsonObject,
        declared: KClass<*>,
        path: String,
    ): KClass<*> {
        val type = json.text(TYPE)
        val className = json.text(CLASS)
        return when {
            type == null && className == null -> declared
            !declared.isSealed -> declared.unlessNamedOtherwise(type, className, path)
            else -> declared.sealedCase(type, className, path)
        }
    }

    private fun KClass<*>.sealedCase(
        type: String?,
        className: String?,
        path: String,
    ): KClass<*> {
        val cases = sealedLeaves()
        val wanted = type ?: className
        val short = cases.filter { it.simpleName == wanted }
        return cases.firstOrNull { it.qualifiedName == className }?.takeIf { agrees(it, type) }
            ?: cases.singleOrNull { caseName(it) == wanted }
            ?: short.singleOrNull()
            ?: throw IllegalArgumentException(
                "${ScalarDecoding.display(path)}: " +
                    if (short.isEmpty()) {
                        "$wanted is not a $simpleName (${cases.joinToString { caseName(it) }})"
                    } else {
                        "$wanted is more than one $simpleName; add $CLASS to pick one"
                    },
            )
    }

    /** Whether `$type` still names [case]: then `$class`, the exact one, decides. */
    private fun KClass<*>.agrees(
        case: KClass<*>,
        type: String?,
    ) = type == null || type == case.simpleName || type == caseName(case)

    /** A plain class takes no other class's name: that JSON is a different state. */
    private fun KClass<*>.unlessNamedOtherwise(
        type: String?,
        className: String?,
        path: String,
    ): KClass<*> {
        val named = if (className != null) className == qualifiedName else type == simpleName
        require(named) { "${ScalarDecoding.display(path)}: ${className ?: type} is not a $simpleName" }
        return this
    }

    private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    /** The case's name from the sealed type down: `Payment.Done` inside `Step`. */
    private fun KClass<*>.caseName(case: KClass<*>): String {
        val inside = "$qualifiedName."
        val name = case.qualifiedName
        return if (name != null && name.startsWith(inside)) name.removePrefix(inside) else case.simpleName.orEmpty()
    }

    private fun KClass<*>.sealedLeaves(): List<KClass<*>> =
        sealedSubclasses.flatMap { if (it.isSealed) it.sealedLeaves() else listOf(it) }
}
