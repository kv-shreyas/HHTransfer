package com.accord.hhtransfer.domain.model

/**
 * The look of a Mapsforge render theme (the `.xml` next to a vector map), gathered into what a person
 * would want to change: the background, every colour it uses, and its styles grouped by the map
 * feature they draw ("Motorway", "Lake", "Town names"). A theme has thousands of rules; editing them
 * one by one would be useless, so styles that draw the same feature the same way are merged.
 */
data class MapTheme(
    /** `#AARRGGBB`, or null when the theme leaves it to Mapsforge. */
    val background: String?,
    val outsideBackground: String?,
    val features: List<ThemeFeature>,
    /** Every colour the theme uses, most used first. */
    val colors: List<ThemeColor>,
)

/** A map feature, such as `highway=motorway`, with every style the theme draws it with. */
data class ThemeFeature(
    /** The tag the theme matches, like `highway=motorway|trunk`; unique within a theme. */
    val key: String,
    val category: ThemeCategory,
    /** For people: "Motorway, trunk". */
    val title: String,
    val styles: List<ThemeStyle>,
) {
    val hasLabels: Boolean get() = styles.any { it.kind.isText }
    val hasShapes: Boolean get() = styles.any { !it.kind.isText }

    private val keys: List<String> get() = key.substringBefore('=', "").split('|').filter { it.isNotBlank() }
    private val values: List<String> get() = key.substringAfter('=', "").split('|')

    /** Whether this feature's rule matches something tagged [tags]. A value of `*` matches any value. */
    fun matches(tags: Map<String, String>): Boolean = keys.any { k -> tags[k]?.let { "*" in values || it in values } == true }

    /** Matches [tags] by value, not just by key: `highway=motorway` rather than `highway=*`. */
    fun matchesExactly(tags: Map<String, String>): Boolean = keys.any { k -> tags[k]?.let { it in values } == true }
}

/**
 * The theme's features that draw [hits], in the order of the hits, the closest match first for
 * each: what someone clicking on the map is most likely pointing at comes first.
 */
fun MapTheme.featuresFor(hits: List<MapHit>): List<ThemeFeature> {
    val found = linkedSetOf<ThemeFeature>()
    hits.forEach { hit ->
        found += features.filter { it.matches(hit.tags) }.sortedBy { if (it.matchesExactly(hit.tags)) 0 else 1 }
    }
    return found.toList()
}

/**
 * One way a feature is drawn. [ids] are the theme elements it stands for, counted in document order;
 * an edit changes all of them. [zoomMin] is the first zoom level it shows at, when the theme says.
 */
data class ThemeStyle(
    val ids: List<Int>,
    val kind: ThemeStyleKind,
    val values: Map<ThemeProperty, String>,
    val zoomMin: Int? = null,
)

/** The render instructions that have a look worth changing. Icons are files, so they're left alone. */
enum class ThemeStyleKind(val title: String, val isText: Boolean, val properties: List<ThemeProperty>) {
    Area("Area", false, listOf(ThemeProperty.Fill, ThemeProperty.Stroke, ThemeProperty.StrokeWidth)),
    Line("Line", false, listOf(ThemeProperty.Stroke, ThemeProperty.StrokeWidth)),
    Circle("Dot", false, listOf(ThemeProperty.Fill, ThemeProperty.Stroke, ThemeProperty.Radius)),
    Caption("Label", true, listOf(ThemeProperty.Fill, ThemeProperty.Stroke, ThemeProperty.FontSize, ThemeProperty.StrokeWidth)),
    PathText("Label along the way", true, listOf(ThemeProperty.Fill, ThemeProperty.Stroke, ThemeProperty.FontSize, ThemeProperty.StrokeWidth)),
    ;

    /** What a property means for this kind: a label's stroke is its halo, a line's stroke is the line. */
    fun titleOf(property: ThemeProperty): String = when (property) {
        ThemeProperty.Fill -> if (isText) "Text" else "Fill"
        ThemeProperty.Stroke -> when {
            isText -> "Halo"
            this == Line -> "Colour"
            else -> "Outline"
        }
        ThemeProperty.StrokeWidth -> when {
            isText -> "Halo width"
            this == Line -> "Width"
            else -> "Outline width"
        }
        ThemeProperty.FontSize -> "Text size"
        ThemeProperty.Radius -> "Size"
    }
}

/** A theme attribute; [attribute] is its name in the XML. */
enum class ThemeProperty(val attribute: String, val isColor: Boolean, val max: Double) {
    Fill("fill", true, 0.0),
    Stroke("stroke", true, 0.0),
    StrokeWidth("stroke-width", false, 40.0),
    FontSize("font-size", false, 72.0),
    Radius("radius", false, 40.0),
}

enum class ThemeCategory(val title: String) {
    Roads("Roads"),
    Paths("Paths & tracks"),
    Railways("Railways"),
    Water("Water"),
    Land("Land & nature"),
    Buildings("Buildings"),
    Boundaries("Boundaries"),
    Places("Places"),
    PointsOfInterest("Points of interest"),
    Other("Other"),
}

data class ThemeColor(val argb: String, val uses: Int)

/**
 * One change to a theme. Edits are kept in order and replayed on the original file, so undo is
 * dropping the last one.
 */
sealed interface ThemeEdit {
    data class Background(val outside: Boolean, val color: String) : ThemeEdit

    /** Every use of [from] anywhere in the theme becomes [to]. */
    data class ReplaceColor(val from: String, val to: String) : ThemeEdit

    data class SetProperty(val ids: List<Int>, val property: ThemeProperty, val value: String) : ThemeEdit

    /** Multiplies every label's text size. */
    data class ScaleText(val factor: Double) : ThemeEdit
}

/** A theme file, as it is and as the editor sees it. */
class ThemeSource(val xml: ByteArray, val theme: MapTheme)

/** A theme to draw a vector map with instead of its own; [name] is shown with the map. */
class MapStyle(val name: String, val xml: ByteArray)

/**
 * A theme saved in this computer's theme library, made for the vector map [mapName] (`India_latest`
 * for `India_latest.map`). [onHandhelds] is true when it is the theme staged next to that map, so the
 * next Clone sends it to the phones.
 */
data class SavedTheme(val name: String, val mapName: String, val path: String, val onHandhelds: Boolean = false)

object ThemeColors {
    private val hexDigits = "0123456789ABCDEF"

    /** `#RGB`, `#RRGGBB` or `#AARRGGBB` as `#AARRGGBB`, or null if it isn't a colour. */
    fun normalize(raw: String?): String? {
        val hex = raw?.trim()?.removePrefix("#")?.uppercase() ?: return null
        if (hex.any { it !in hexDigits }) return null
        return when (hex.length) {
            3 -> "#FF" + hex.map { "$it$it" }.joinToString("")
            6 -> "#FF$hex"
            8 -> "#$hex"
            else -> null
        }
    }

    fun argb(color: String): Long = normalize(color)?.drop(1)?.toLong(16) ?: 0xFF000000

    fun format(argb: Long): String = "#" + (argb and 0xFFFFFFFF).toString(16).uppercase().padStart(8, '0')

    /** How the theme file writes it: no alpha when the colour is opaque, as theme authors do. */
    fun forTheme(color: String): String {
        val argb = normalize(color) ?: return color
        return if (argb.startsWith("#FF")) "#" + argb.drop(3) else argb
    }
}

object ThemeNames {
    const val MAX_LENGTH = 60
    private const val FORBIDDEN = "\\/:*?\"<>|"

    /** Why [name] can't name a saved theme, or null when it can. */
    fun problem(name: String): ValidationProblem? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> ValidationProblem.ThemeNameBlank
            trimmed.length > MAX_LENGTH -> ValidationProblem.ThemeNameTooLong(MAX_LENGTH)
            trimmed.any { it in FORBIDDEN } -> ValidationProblem.ThemeNameForbiddenCharacters
            trimmed.startsWith(".") -> ValidationProblem.ThemeNameStartsWithDot
            else -> null
        }
    }
}

/** `India_latest` for `India_latest.map`: the name saved themes are kept under. */
val OfflineMapFile.themeMapName: String get() = name.removeSuffix(FileExtensions.VECTOR_MAP_SUFFIX).removeSuffix(FileExtensions.VECTOR_MAP_SUFFIX.uppercase())

object ThemeNumbers {
    /** As a theme writes it: 1.5 stays 1.5, 2.0 becomes 2, 1.23456 becomes 1.23. */
    fun format(value: Double): String {
        val hundredths = kotlin.math.round(value * 100).toLong()
        val whole = hundredths / 100
        val fraction = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
        return if (fraction.isEmpty()) "$whole" else "$whole.$fraction"
    }
}
