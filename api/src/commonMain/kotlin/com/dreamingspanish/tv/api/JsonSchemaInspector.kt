package com.dreamingspanish.tv.api

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.serializer

/**
 * Inspects decoded JSON payloads against Kotlinx Serialization descriptors, logs any
 * unknown properties to Logcat (`DreamingSpanishSchema`), and decodes leniently without
 * failing on unrecognized keys.
 */
object JsonSchemaInspector {

    private const val TAG = "DreamingSpanishSchema"
    private const val MAX_ARRAY_SAMPLE = 5

    @OptIn(ExperimentalSerializationApi::class)
    fun findUnknownKeys(
        element: JsonElement,
        descriptor: SerialDescriptor,
        path: String = "$"
    ): Set<String> {
        val unknown = linkedSetOf<String>()
        collectUnknownKeys(element, descriptor, path, unknown)
        return unknown
    }

    @OptIn(ExperimentalSerializationApi::class)
    private fun collectUnknownKeys(
        element: JsonElement,
        descriptor: SerialDescriptor,
        path: String,
        unknown: MutableSet<String>
    ) {
        when {
            element is JsonObject && descriptor.kind == StructureKind.CLASS -> {
                val knownNames = HashMap<String, SerialDescriptor>(descriptor.elementsCount)
                for (i in 0 until descriptor.elementsCount) {
                    knownNames[descriptor.getElementName(i)] = descriptor.getElementDescriptor(i)
                }
                for ((key, child) in element) {
                    val childDescriptor = knownNames[key]
                    if (childDescriptor == null) {
                        unknown.add("$path.$key (${child::class.simpleName})")
                    } else {
                        collectUnknownKeys(child, childDescriptor, "$path.$key", unknown)
                    }
                }
            }
            element is JsonArray && descriptor.kind == StructureKind.LIST && descriptor.elementsCount > 0 -> {
                val itemDescriptor = descriptor.getElementDescriptor(0)
                for (i in 0 until minOf(element.size, MAX_ARRAY_SAMPLE)) {
                    collectUnknownKeys(element[i], itemDescriptor, "$path[]", unknown)
                }
            }
            element is JsonObject && descriptor.kind == StructureKind.MAP && descriptor.elementsCount >= 2 -> {
                val valueDescriptor = descriptor.getElementDescriptor(1)
                var count = 0
                for ((_, child) in element) {
                    if (count++ >= MAX_ARRAY_SAMPLE) break
                    collectUnknownKeys(child, valueDescriptor, "$path.*", unknown)
                }
            }
        }
    }

    fun logUnknownIfAny(endpoint: String, element: JsonElement, descriptor: SerialDescriptor) {
        runCatching {
            val unknown = findUnknownKeys(element, descriptor)
            if (unknown.isNotEmpty()) {
                logApiWarning(
                    TAG,
                    "[$endpoint] Unknown JSON properties (${unknown.size}): ${unknown.joinToString(", ")}"
                )
            }
        }
    }
}

internal suspend inline fun <reified T> HttpResponse.decodeLenient(endpoint: String): T {
    val raw = bodyAsText()
    val element = try {
        DreamingSpanishJson.instance.parseToJsonElement(raw)
    } catch (e: Throwable) {
        logApiError("DreamingSpanishApi", "[$endpoint] Failed to parse JSON: ${raw.take(400)}", e)
        throw e
    }
    JsonSchemaInspector.logUnknownIfAny(endpoint, element, serializer<T>().descriptor)
    return try {
        DreamingSpanishJson.instance.decodeFromJsonElement<T>(element)
    } catch (e: Throwable) {
        logApiError(
            "DreamingSpanishApi",
            "[$endpoint] JSON decode error for ${T::class.simpleName}: ${e.message}. Sample: ${raw.take(400)}",
            e
        )
        throw e
    }
}
