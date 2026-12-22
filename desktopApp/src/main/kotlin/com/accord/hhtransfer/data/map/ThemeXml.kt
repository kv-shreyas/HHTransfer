package com.accord.hhtransfer.data.map

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MapTheme
import com.accord.hhtransfer.domain.model.ThemeCategory
import com.accord.hhtransfer.domain.model.ThemeColor
import com.accord.hhtransfer.domain.model.ThemeColors
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.domain.model.ThemeFeature
import com.accord.hhtransfer.domain.model.ThemeNumbers
import com.accord.hhtransfer.domain.model.ThemeProperty
import com.accord.hhtransfer.domain.model.ThemeStyle
import com.accord.hhtransfer.domain.model.ThemeStyleKind
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.xml.sax.SAXException

/**
 * Reads a Mapsforge render theme into a [MapTheme] and makes [ThemeEdit]s to it. Styles are counted
 * in document order, so the ids in a [MapTheme] point at the same elements every time the same file
 * is read, and edits never add or remove elements.
 */
internal object ThemeXml {

    private val kinds = mapOf(
        "area" to ThemeStyleKind.Area,
        "line" to ThemeStyleKind.Line,
        "circle" to ThemeStyleKind.Circle,
        "caption" to ThemeStyleKind.Caption,
        "pathText" to ThemeStyleKind.PathText,
    )
    private const val BACKGROUND = "map-background"
    private const val OUTSIDE = "map-background-outside"
    private val colorAttributes = listOf("fill", "stroke", BACKGROUND, OUTSIDE)

    fun read(xml: ByteArray): MapTheme {
        val document = parse(xml)
        val root = document.documentElement
        val styles = styleElements(document)

        val features = linkedMapOf<String, FeatureBuilder>()
        styles.forEachIndexed { id, element ->
            val kind = kinds.getValue(element.name)
            val match = featureOf(element)
            val values = kind.properties.mapNotNull { property ->
                val raw = element.getAttribute(property.attribute).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val value = if (property.isColor) ThemeColors.normalize(raw) ?: return@mapNotNull null else raw.trim()
                property to value
            }.toMap()
            features.getOrPut(match.key) { FeatureBuilder(match) }.add(id, kind, values, zoomMinOf(element))
        }

        val colors = mutableMapOf<String, Int>()
        (listOf(root) + styles).forEach { element ->
            colorAttributes.forEach { name -> ThemeColors.normalize(element.getAttribute(name).takeIf { it.isNotBlank() })?.let { colors.merge(it, 1, Int::plus) } }
        }

        return MapTheme(
            background = ThemeColors.normalize(root.getAttribute(BACKGROUND).takeIf { it.isNotBlank() }),
            outsideBackground = ThemeColors.normalize(root.getAttribute(OUTSIDE).takeIf { it.isNotBlank() }),
            features = features.values.map { it.build() }.sortedWith(compareBy({ it.category.ordinal }, { it.title.lowercase() })),
            colors = colors.map { (color, uses) -> ThemeColor(color, uses) }.sortedWith(compareByDescending<ThemeColor> { it.uses }.thenBy { it.argb }),
        )
    }

    fun apply(xml: ByteArray, edits: List<ThemeEdit>): ByteArray {
        if (edits.isEmpty()) return xml
        val document = parse(xml)
        val root = document.documentElement
        val styles = styleElements(document)
        for (edit in edits) {
            when (edit) {
                is ThemeEdit.Background -> root.setAttribute(if (edit.outside) OUTSIDE else BACKGROUND, ThemeColors.forTheme(edit.color))

                is ThemeEdit.ReplaceColor -> {
                    val from = ThemeColors.normalize(edit.from) ?: continue
                    (listOf(root) + styles).forEach { element ->
                        colorAttributes.forEach { name ->
                            if (element.hasAttribute(name) && ThemeColors.normalize(element.getAttribute(name)) == from) {
                                element.setAttribute(name, ThemeColors.forTheme(edit.to))
                            }
                        }
                    }
                }

                is ThemeEdit.SetProperty -> {
                    val value = if (edit.property.isColor) {
                        ThemeColors.normalize(edit.value)?.let(ThemeColors::forTheme)
                    } else {
                        edit.value.toDoubleOrNull()?.takeIf { it >= 0 }?.coerceAtMost(edit.property.max)?.let(::number)
                    } ?: continue
                    edit.ids.forEach { id -> styles.getOrNull(id)?.setAttribute(edit.property.attribute, value) }
                }

                is ThemeEdit.ScaleText -> styles.forEach { element ->
                    if (kinds[element.name]?.isText == true) {
                        element.getAttribute(ThemeProperty.FontSize.attribute).toDoubleOrNull()?.let { size ->
                            element.setAttribute(ThemeProperty.FontSize.attribute, number((size * edit.factor).coerceIn(1.0, ThemeProperty.FontSize.max)))
                        }
                    }
                }
            }
        }
        return write(document)
    }

    private val Element.name: String get() = localName ?: tagName

    private fun parse(xml: ByteArray): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            // A theme is the user's own file, but it is still never allowed to pull in other files.
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            isXIncludeAware = false
            isExpandEntityReferences = false
        }
        val document = try {
            factory.newDocumentBuilder().apply { setErrorHandler(null) }.parse(ByteArrayInputStream(xml))
        } catch (error: SAXException) {
            throw HostError.Invalid(ValidationProblem.ThemeUnreadable(error.message.orEmpty()))
        }
        if (document.documentElement?.name != "rendertheme") throw HostError.Invalid(ValidationProblem.NotATheme)
        return document
    }

    private fun write(document: Document): ByteArray {
        document.xmlStandalone = true
        val transformer = TransformerFactory.newInstance().newTransformer().apply {
            setOutputProperty(OutputKeys.ENCODING, "UTF-8")
            setOutputProperty(OutputKeys.INDENT, "no")
        }
        return ByteArrayOutputStream().use { out ->
            transformer.transform(DOMSource(document), StreamResult(out))
            out.toByteArray()
        }
    }

    private fun styleElements(document: Document): List<Element> {
        val found = mutableListOf<Element>()
        fun walk(parent: Element) {
            var node = parent.firstChild
            while (node != null) {
                if (node is Element) {
                    if (node.name in kinds) found += node
                    walk(node)
                }
                node = node.nextSibling
            }
        }
        walk(document.documentElement)
        return found
    }

    private fun ancestorRules(element: Element): Sequence<Element> =
        generateSequence(element.parentNode as? Element) { it.parentNode as? Element }.filter { it.name == "rule" }

    private fun zoomMinOf(element: Element): Int? =
        ancestorRules(element).firstNotNullOfOrNull { it.getAttribute("zoom-min").toIntOrNull() }

    // ---- Which feature a style draws --------------------------------------------------------------

    private class Match(val key: String, val category: ThemeCategory, val title: String)

    /** Keys that say what a thing is. Others (name, tunnel, surface, access…) only say how it looks. */
    private val primaryKeys = listOf(
        "highway", "railway", "aerialway", "waterway", "water", "wetland", "natural", "landuse", "landcover", "leisure",
        "building", "boundary", "admin_level", "place", "amenity", "tourism", "shop", "historic", "man_made", "sport",
        "power", "aeroway", "barrier", "military", "route", "piste:type",
    )
    private val anyValue = setOf("*", "~", "")

    /**
     * The nearest enclosing rule that names what the feature is: `highway=motorway` for a motorway
     * tunnel's line, not `tunnel=yes`. Failing that, the nearest rule with any real tag.
     */
    private fun featureOf(element: Element): Match {
        val rules = ancestorRules(element).map { it.getAttribute("k") to it.getAttribute("v") }.toList()
        val primary = rules.firstOrNull { (k, v) -> k.split('|').any { it in primaryKeys } && v !in anyValue }
            ?: rules.firstOrNull { (k, v) -> k !in anyValue && k != "name" && v !in anyValue }
            ?: rules.firstOrNull { (k, _) -> k.split('|').any { it in primaryKeys } }
            ?: return Match("other", ThemeCategory.Other, "Everything else")
        val (k, v) = primary
        val key = k.split('|').first { it.isNotBlank() }
        return Match("$k=$v", categoryOf(key, v), titleOf(k, v))
    }

    private fun categoryOf(key: String, value: String): ThemeCategory {
        val values = value.split('|')
        val waterValues = setOf("water", "coastline", "sea", "bay", "strait", "wetland", "spring", "glacier", "reservoir", "basin", "riverbank")
        return when (key) {
            "highway" -> if (values.all { it in setOf("path", "footway", "track", "cycleway", "steps", "bridleway", "ladder", "via_ferrata", "byway", "pedestrian") }) ThemeCategory.Paths else ThemeCategory.Roads
            "railway", "aerialway" -> ThemeCategory.Railways
            "waterway", "water", "wetland" -> ThemeCategory.Water
            "natural", "landuse", "landcover", "leisure" -> if (values.any { it in waterValues }) ThemeCategory.Water else ThemeCategory.Land
            "building" -> ThemeCategory.Buildings
            "boundary", "admin_level" -> ThemeCategory.Boundaries
            "place" -> ThemeCategory.Places
            "amenity", "tourism", "shop", "historic", "man_made", "sport", "power", "aeroway", "barrier", "military" -> ThemeCategory.PointsOfInterest
            else -> ThemeCategory.Other
        }
    }

    private fun titleOf(k: String, v: String): String {
        fun words(text: String) = text.replace('_', ' ').replace(':', ' ').trim()
        val values = if (v in anyValue) "all" else v.split('|').filter { it.isNotBlank() }.joinToString(", ") { words(it) }
        val title = if (k.split('|').any { it in primaryKeys } && v !in anyValue) values else "${words(k.replace("|", " or "))}: $values"
        val capitalised = title.replaceFirstChar { it.uppercase() }
        return if (capitalised.length > 60) capitalised.take(59).trimEnd(',', ' ') + "…" else capitalised
    }

    private class FeatureBuilder(private val match: Match) {
        private class Group(val kind: ThemeStyleKind, val values: Map<ThemeProperty, String>) {
            val ids = mutableListOf<Int>()
            var zoomMin: Int? = null
        }

        private val groups = linkedMapOf<Pair<ThemeStyleKind, Map<ThemeProperty, String>>, Group>()

        fun add(id: Int, kind: ThemeStyleKind, values: Map<ThemeProperty, String>, zoomMin: Int?) {
            val group = groups.getOrPut(kind to values) { Group(kind, values) }
            group.ids += id
            if (zoomMin != null) group.zoomMin = minOf(group.zoomMin ?: zoomMin, zoomMin)
        }

        fun build() = ThemeFeature(
            key = match.key,
            category = match.category,
            title = match.title,
            styles = groups.values.map { ThemeStyle(it.ids.toList(), it.kind, it.values, it.zoomMin) },
        )
    }

    private fun number(value: Double): String = ThemeNumbers.format(value)
}
