package com.ryko.otakupagestudio.ui.screens

import android.content.Context
import android.net.Uri
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class DailyTemplateText(
    val role: String,
    val x: Float,
    val y: Float,
    val fontSize: Float,
    val color: Long,
    val weight: Int
)
data class DailyTemplateDefinition(
    val name: String,
    val width: Int,
    val height: Int,
    val texts: List<DailyTemplateText>,
    val fullBleed: Boolean
)

object DailyTemplateXml {
    fun read(context: Context, uri: Uri): DailyTemplateDefinition {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Cannot open selected XML file" }
            parser.setInput(input, "UTF-8")
            var name = "Imported template"
            var width = 1080
            var height = 1350
            var fullBleed = true
            val texts = mutableListOf<DailyTemplateText>()
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name.lowercase()) {
                        "otaku-template" -> name = parser.getAttributeValue(null, "name") ?: name
                        "canvas" -> {
                            width = parser.getAttributeValue(null, "width")?.toIntOrNull() ?: width
                            height = parser.getAttributeValue(null, "height")?.toIntOrNull() ?: height
                        }
                        "background" -> fullBleed = parser.getAttributeValue(null, "type") == "image"
                        "text" -> {
                            val role = parser.getAttributeValue(null, "role") ?: parser.getAttributeValue(null, "id") ?: "other"
                            val x = parser.getAttributeValue(null, "x")?.toFloatOrNull() ?: .08f
                            val y = parser.getAttributeValue(null, "y")?.toFloatOrNull() ?: .1f
                            val size = parser.getAttributeValue(null, "fontSize")?.toFloatOrNull() ?: 32f
                            val weight = parser.getAttributeValue(null, "weight")?.toIntOrNull() ?: 700
                            val colorText = parser.getAttributeValue(null, "color") ?: "#FFFFFFFF"
                            val color = runCatching { android.graphics.Color.parseColor(colorText).toLong() }.getOrDefault(0xFFFFFFFF)
                            texts.add(DailyTemplateText(role, x.coerceIn(0f,.95f), y.coerceIn(0f,.95f), size.coerceIn(8f,160f), color, weight.coerceIn(100,900)))
                        }
                    }
                }
                event = parser.next()
            }
            require(texts.isNotEmpty()) { "The XML contains no editable text layer definitions" }
            return DailyTemplateDefinition(name, width.coerceIn(256,4096), height.coerceIn(256,4096), texts, fullBleed)
        }
    }
}
