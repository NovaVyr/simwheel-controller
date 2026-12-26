package com.simwheel.controller.data

import kotlin.math.roundToInt

/**
 * Serializer JSON kecil untuk [LayoutConfig] (disimpan di DataStore).
 *
 * Sengaja tanpa dependensi org.json / kotlinx.serialization supaya bisa diuji di unit test JVM
 * dan tidak menambah ukuran APK. Format ditulis sendiri, hanya membaca bentuk yang kita hasilkan;
 * input rusak / kosong selalu jatuh kembali ke preset GT.
 */
object LayoutJson {

    const val VERSION = 1

    private val PRESET_REGEX = Regex("\"preset\"\\s*:\\s*\"([A-Z0-9_]+)\"")
    private val GYRO_REGEX = Regex("\"gyroRightStick\"\\s*:\\s*(true|false)")
    private val ELEMENT_REGEX = Regex("\\{[^{}]*\"id\"\\s*:\\s*\"([A-Z0-9_]+)\"[^{}]*\\}")
    private val X_REGEX = Regex("\"x\"\\s*:\\s*(-?[0-9.eE+]+)")
    private val Y_REGEX = Regex("\"y\"\\s*:\\s*(-?[0-9.eE+]+)")
    private val W_REGEX = Regex("\"w\"\\s*:\\s*(-?[0-9.eE+]+)")
    private val H_REGEX = Regex("\"h\"\\s*:\\s*(-?[0-9.eE+]+)")
    private val VISIBLE_REGEX = Regex("\"v\"\\s*:\\s*(true|false)")

    fun encode(config: LayoutConfig): String = buildString {
        append("{\"version\":").append(VERSION)
        append(",\"preset\":\"").append(config.preset.name).append('"')
        append(",\"gyroRightStick\":").append(config.gyroRightStick)
        append(",\"elements\":[")
        config.items.forEachIndexed { index, item ->
            if (index > 0) append(',')
            append("{\"id\":\"").append(item.id.name).append('"')
            append(",\"x\":").append(format(item.rect.x))
            append(",\"y\":").append(format(item.rect.y))
            append(",\"w\":").append(format(item.rect.width))
            append(",\"h\":").append(format(item.rect.height))
            append(",\"v\":").append(item.visible)
            append('}')
        }
        append("]}")
    }

    fun decode(text: String?): LayoutConfig {
        if (text.isNullOrBlank()) return LayoutPresets.gt()

        val preset = PRESET_REGEX.find(text)?.groupValues?.get(1)
            ?.let { name -> LayoutPreset.entries.firstOrNull { it.name == name } }
            ?: LayoutPreset.GT

        val parsed = HashMap<LayoutElementId, LayoutItem>()
        ELEMENT_REGEX.findAll(text).forEach { match ->
            val id = LayoutElementId.entries.firstOrNull { it.name == match.groupValues[1] }
                ?: return@forEach
            val body = match.value
            val x = floatField(body, X_REGEX) ?: return@forEach
            val y = floatField(body, Y_REGEX) ?: return@forEach
            val w = floatField(body, W_REGEX) ?: return@forEach
            val h = floatField(body, H_REGEX) ?: return@forEach
            val visible = VISIBLE_REGEX.find(body)?.groupValues?.get(1) != "false"
            parsed[id] = LayoutItem(
                id = id,
                rect = LayoutMath.normalize(
                    LayoutRect(x, y, w, h),
                    id.minWidth,
                    id.minHeight,
                ),
                // Elemen inti tidak boleh hilang walau file JSON diedit manual.
                visible = if (id.optional) visible else true,
            )
        }

        // JSON valid tetapi tanpa elemen = file rusak/versi lain: pakai preset utuh.
        val base = LayoutPresets.create(preset)
        if (parsed.isEmpty()) return base

        val items = base.items.map { parsed[it.id] ?: it }
        val gyroRightStick = GYRO_REGEX.find(text)?.groupValues?.get(1) == "true"
        return LayoutConfig(
            preset = preset,
            gyroRightStick = gyroRightStick,
            items = items,
        )
    }

    private fun floatField(text: String, regex: Regex): Float? =
        regex.find(text)?.groupValues?.get(1)?.toFloatOrNull()

    /** 4 desimal cukup (presisi grid 2.5%); Float.toString selalu memakai titik desimal. */
    private fun format(value: Float): String {
        val scaled = (value.coerceIn(0f, 1f) * 10_000f).roundToInt()
        return (scaled / 10_000f).toString()
    }
}
