package com.codex.llmdashboard.data

import org.json.JSONArray
import org.json.JSONObject

object JsonPath {
    fun read(json: String, path: String): String? {
        val cleanPath = path.trim()
        if (cleanPath.isEmpty()) return null

        val root: Any = when (json.trim().firstOrNull()) {
            '[' -> JSONArray(json)
            else -> JSONObject(json)
        }

        var current: Any? = root
        for (segment in split(cleanPath)) {
            current = readSegment(current, segment) ?: return null
        }
        return when (current) {
            null, JSONObject.NULL -> null
            is JSONObject, is JSONArray -> current.toString()
            else -> current.toString()
        }
    }

    fun readNumber(json: String, path: String): Double? =
        read(json, path)
            ?.trim()
            ?.removeSuffix("%")
            ?.replace(",", "")
            ?.toDoubleOrNull()

    fun listPrimitiveFields(json: String): List<JsonFieldOption> {
        val root: Any = when (json.trim().firstOrNull()) {
            '[' -> JSONArray(json)
            else -> JSONObject(json)
        }
        val fields = mutableListOf<JsonFieldOption>()
        collectPrimitiveFields(root, "", fields)
        return fields
    }

    private fun readSegment(current: Any?, segment: String): Any? {
        if (current == null || current == JSONObject.NULL) return null
        return when (current) {
            is JSONObject -> if (current.has(segment)) current.opt(segment) else null
            is JSONArray -> segment.toIntOrNull()?.let { index ->
                if (index in 0 until current.length()) current.opt(index) else null
            }
            else -> null
        }
    }

    private fun split(path: String): List<String> {
        val expanded = path.replace(Regex("\\[(\\d+)]"), ".$1")
        return expanded.split('.').filter { it.isNotBlank() }
    }

    private fun collectPrimitiveFields(
        current: Any?,
        path: String,
        fields: MutableList<JsonFieldOption>,
    ) {
        when (current) {
            null, JSONObject.NULL -> Unit
            is JSONObject -> {
                val keys = current.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val nextPath = if (path.isBlank()) key else "$path.$key"
                    collectPrimitiveFields(current.opt(key), nextPath, fields)
                }
            }
            is JSONArray -> {
                for (index in 0 until current.length()) {
                    val nextPath = if (path.isBlank()) index.toString() else "$path.$index"
                    collectPrimitiveFields(current.opt(index), nextPath, fields)
                }
            }
            else -> fields += JsonFieldOption(
                path = path,
                value = current.toString().take(120),
            )
        }
    }
}
