package com.fangjet.weather.domain

import com.fangjet.weather.util.localDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement

/**
 * A look for a day or a stretch of days: the pets' props, the hero card's colours and caption, and
 * a warmer tint on the cards below. Themes are data, not code: the app ships them in
 * res/raw/seasonal_themes.json and Remote Config's `seasonal_themes` can replace the whole list, so a
 * new theme needs no app update as long as it uses decorations the app can draw. `seasonal_themes_enabled` switches them all off. Today's theme comes from the city's own
 * date, so it ends by itself when its day does. Same format and rules as iOS's SeasonalTheme.
 */
data class SeasonalTheme(
    // Stable, lowercase ("halloween").
    val id: String,
    val dates: DateRule,
    val colors: Colors,
    val captions: Captions,
    // What the pet scene adds. Names this version can't draw are dropped, so a newer theme still
    // shows its colours and captions here.
    val decorations: Set<SceneDecoration>,
) {
    /** 0xRRGGBB colours. */
    data class Colors(
        val heroDay: Int,
        val heroNight: Int,
        val inkDay: Int,
        val inkNight: Int,
        // The cards below the hero, in light and dark mode.
        val cardLight: Int,
        val cardDark: Int,
        // Each tile's icon and label ("Feels like"); null keeps the brand colour. accentLight and
        // accentDark, which coloured the old section headers, are ignored if a theme still has them.
        val tileHeaderLight: Int?,
        val tileHeaderDark: Int?,
    )

    data class Captions(
        val day: List<String>,
        val night: List<String>,
    )

    /**
     * The caption at [local] time in the city when it's [dark] there by the clock: the night one
     * from sunset on the theme's day, the day one before. From midnight to sunrise it's dark (the
     * night colours show) but the night is the one before, so the caption is still the day's ("Too
     * many doorbells" at 3 AM would be wrong). Any dark hour before noon is before dawn. Same rule
     * as iOS's.
     */
    fun captionAt(
        dark: Boolean,
        local: LocalDateTime,
    ): String? = caption(night = dark && local.hour >= 12, date = local.date)

    /** One caption per day, picked by the city's date; null when the theme has none. */
    fun caption(
        night: Boolean,
        date: LocalDate,
    ): String? {
        val options = if (night) captions.night else captions.day
        return options.takeIf { it.isNotEmpty() }?.let { it[date.dayOfYear % it.size] }
    }
}

/**
 * When a theme applies, in the city's own calendar. JSON: `{"type": "fixed", "month": 10, "day": 31}`,
 * `{"type": "range", "from": [12, 24], "through": [1, 1]}` or `{"type": "nthWeekday", "month": 11,
 * "weekday": 5, "n": 4}` (Thanksgiving; weekday 1 is Sunday, as on iOS, and n -1 is the last).
 */
sealed interface DateRule {
    fun contains(date: LocalDate): Boolean

    data class Fixed(
        val month: Int,
        val day: Int,
    ) : DateRule {
        override fun contains(date: LocalDate) = date.month.number == month && date.day == day
    }

    /** Both ends included; may cross New Year. */
    data class Range(
        val fromMonth: Int,
        val fromDay: Int,
        val throughMonth: Int,
        val throughDay: Int,
    ) : DateRule {
        override fun contains(date: LocalDate): Boolean {
            val today = date.month.number * 100 + date.day
            val start = fromMonth * 100 + fromDay
            val end = throughMonth * 100 + throughDay
            return if (start <= end) today in start..end else today >= start || today <= end
        }
    }

    data class NthWeekday(
        val month: Int,
        val weekday: Int,
        val n: Int,
    ) : DateRule {
        override fun contains(date: LocalDate): Boolean {
            // java.time numbers Monday 1 to Sunday 7; the JSON, like iOS, Sunday 1 to Saturday 7.
            if (date.month.number != month || date.dayOfWeek.isoDayNumber % 7 + 1 != weekday) return false
            return if (n > 0) (date.day - 1) / 7 + 1 == n else date.day + 7 > date.daysInMonth()
        }
    }
}

/**
 * The extras a theme can ask the pet scene for, by their JSON name. Adding one means drawing it in
 * PetScene (and iOS's); a theme naming one this version doesn't know just goes without it.
 */
enum class SceneDecoration(
    val jsonName: String,
) {
    // Bats by day; bats and stars after dark.
    BATS("bats"),

    // Misty's witch hat, by day.
    WITCH_HAT("witchHat"),

    // Sunny's bandana, by day.
    BANDANA("bandana"),

    // A jack-o'-lantern on Misty's side, lit after dark.
    JACK_O_LANTERN("jackOLantern"),

    // Autumn leaves drifting through the sky, where the bats go; dimmer after dark.
    AUTUMN_LEAVES("autumnLeaves"),

    // A pie on the ground on Misty's side, where the jack-o'-lantern goes; steaming by day.
    PIE("pie"),
}

/**
 * What the pets wear or hold in the scene, and whose it is. A costume takes the place of only its
 * own pet's accessory in the same spot; the umbrella is over both of them and is never replaced.
 */
enum class PetAccessory(
    val pet: Pet?,
    val spot: Spot?,
) {
    UMBRELLA(null, null),
    SUNNY_SUNGLASSES(Pet.SUNNY, Spot.HEAD),
    SUNNY_SCARF(Pet.SUNNY, Spot.NECK),
    MISTY_SCARF(Pet.MISTY, Spot.NECK),
    MISTY_WITCH_HAT(Pet.MISTY, Spot.HEAD),
    SUNNY_BANDANA(Pet.SUNNY, Spot.NECK),
    ;

    enum class Pet { SUNNY, MISTY }

    enum class Spot { HEAD, NECK }
}

/**
 * The accessories the scene draws for [mood] with today's [decorations]: the mood's own (the
 * umbrella, Sunny's sunglasses, the scarves) and, while it's light by the clock ([dark] false), the
 * theme's costumes. Asleep after dark the pets have taken their costumes off. A costume replaces
 * only what it covers on its own pet: Misty's witch hat her head accessory, Sunny's bandana his
 * neck one (his scarf), so the other pet keeps theirs. Same rule as iOS's.
 */
fun sceneAccessories(
    mood: PetMood,
    decorations: Set<SceneDecoration>,
    dark: Boolean,
): Set<PetAccessory> {
    val costumes =
        buildSet {
            if (!dark && SceneDecoration.WITCH_HAT in decorations) add(PetAccessory.MISTY_WITCH_HAT)
            if (!dark && SceneDecoration.BANDANA in decorations) add(PetAccessory.SUNNY_BANDANA)
        }
    val moodOwn =
        when (mood) {
            PetMood.RAIN -> listOf(PetAccessory.UMBRELLA)
            PetMood.SUNNY -> listOf(PetAccessory.SUNNY_SUNGLASSES)
            PetMood.SNOW, PetMood.COLD -> listOf(PetAccessory.SUNNY_SCARF, PetAccessory.MISTY_SCARF)
            else -> emptyList()
        }
    return costumes + moodOwn.filter { own -> costumes.none { it.pet == own.pet && it.spot == own.spot } }
}

object SeasonalThemes {
    /** The built-in themes, as JSON in Remote Config's schema. */
    const val BUILT_IN_JSON: String = BUILT_IN_SEASONAL_THEMES_JSON

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * The themes in [text] this version can read: one with a date rule, colour or field it doesn't
     * know is skipped, so a theme written for a newer version doesn't take the others with it. Null
     * when [text] isn't a list, or none of its themes can be read, so a bad Remote Config value falls
     * back to the list shipped in the app rather than switching every theme off. Same rule as iOS's.
     */
    fun parse(text: String): List<SeasonalTheme>? {
        val entries = runCatching { json.decodeFromString<List<JsonElement>>(text) }.getOrNull() ?: return null
        val themes =
            entries.mapNotNull { entry ->
                runCatching { json.decodeFromJsonElement<ThemeDto>(entry).toTheme() }.getOrNull()
            }
        return themes.takeUnless { it.isEmpty() && entries.isNotEmpty() }
    }

    /** Today's theme in the city's own calendar; null on an ordinary day. The earlier wins a tie. */
    fun themeOn(
        epochSeconds: Long,
        utcOffsetSeconds: Int,
        themes: List<SeasonalTheme>,
    ): SeasonalTheme? {
        val date = localDate(epochSeconds, utcOffsetSeconds)
        return themes.firstOrNull { it.dates.contains(date) }
    }

    @Serializable
    private data class ThemeDto(
        val id: String,
        val dates: DateRuleDto,
        val colors: ColorsDto,
        // Null is the same as leaving them out, as on iOS.
        val captions: CaptionsDto? = null,
        val decorations: List<String>? = null,
    ) {
        fun toTheme() =
            SeasonalTheme(
                id = id,
                dates = dates.toRule(),
                colors = colors.toColors(),
                captions = SeasonalTheme.Captions(captions?.day.orEmpty(), captions?.night.orEmpty()),
                decorations =
                    decorations
                        .orEmpty()
                        .mapNotNull { name ->
                            SceneDecoration.entries.firstOrNull { it.jsonName == name }
                        }.toSet(),
            )
    }

    @Serializable
    private data class DateRuleDto(
        val type: String,
        val month: Int? = null,
        val day: Int? = null,
        val from: List<Int>? = null,
        val through: List<Int>? = null,
        val weekday: Int? = null,
        val n: Int? = null,
    ) {
        fun toRule(): DateRule =
            when (type) {
                "fixed" -> DateRule.Fixed(requireNotNull(month), requireNotNull(day))
                "range" -> {
                    val (fromMonth, fromDay) = requireNotNull(from).also { require(it.size == 2) }
                    val (throughMonth, throughDay) = requireNotNull(through).also { require(it.size == 2) }
                    DateRule.Range(fromMonth, fromDay, throughMonth, throughDay)
                }
                "nthWeekday" -> DateRule.NthWeekday(requireNotNull(month), requireNotNull(weekday), requireNotNull(n))
                else -> throw IllegalArgumentException("Unknown date rule $type")
            }
    }

    @Serializable
    private data class ColorsDto(
        val heroDay: String,
        val heroNight: String,
        val inkDay: String,
        val inkNight: String,
        val cardLight: String,
        val cardDark: String,
        val tileHeaderLight: String? = null,
        val tileHeaderDark: String? = null,
    ) {
        fun toColors() =
            SeasonalTheme.Colors(
                heroDay = rgb(heroDay),
                heroNight = rgb(heroNight),
                inkDay = rgb(inkDay),
                inkNight = rgb(inkNight),
                cardLight = rgb(cardLight),
                cardDark = rgb(cardDark),
                tileHeaderLight = tileHeaderLight?.let(::rgb),
                tileHeaderDark = tileHeaderDark?.let(::rgb),
            )
    }

    @Serializable
    private data class CaptionsDto(
        val day: List<String>? = null,
        val night: List<String>? = null,
    )

    /** "#F5A94E" to 0xF5A94E. */
    private fun rgb(hex: String): Int {
        val digits = hex.removePrefix("#")
        require(digits.length == 6 && digits.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) { "Not #RRGGBB: $hex" }
        return digits.toInt(16)
    }
}

/** How many days this date's month has. */
private fun LocalDate.daysInMonth(): Int =
    LocalDate(year, month, 1)
        .plus(1, DateTimeUnit.MONTH)
        .minus(1, DateTimeUnit.DAY)
        .day
