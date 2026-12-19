package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.TimeZone

val MANILA_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Manila")

enum class SeasonalThemeKey(val label: String, val emoji: String) {
    NONE("None", "✨"),
    CHRISTMAS("Christmas Lights & Snow", "🎄"),
    NEW_YEAR("New Year Fireworks", "🎆"),
    VALENTINE("Valentine's Hearts", "💖"),
    HALLOWEEN("Halloween Spooks", "🎃"),
    BONIFACIO("Bonifacio Day", "🇵🇭"),
    INDEPENDENCE("Independence Day", "🇵🇭"),
    RIZAL("Rizal Day", "📚"),
    LABOR("Labor Day", "🛠️"),
    HOLY_WEEK("Holy Week & Easter", "🕊️"),
    HEROES("National Heroes Day", "🌟"),
    BIRTHDAY("Happy Birthday", "🎂"),
    FESTIVE("Festive Celebration", "🎉");

    companion object {
        fun fromRaw(raw: String): SeasonalThemeKey =
            entries.firstOrNull { it.name == raw.uppercase() } ?: NONE
    }
}

data class ManilaDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) {
    val dateKey: String
        get() = "%04d-%02d-%02d".format(year, month, day)

    val displayLabel: String
        get() = "${monthShortName(month)} $day, $year"

    val monthDayLabel: String
        get() = "${monthFullName(month)} $day"
}

fun nowInManila(nowMillis: Long = System.currentTimeMillis()): ManilaDate {
    val cal = Calendar.getInstance(MANILA_TIME_ZONE)
    cal.timeInMillis = nowMillis
    return ManilaDate(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        day = cal.get(Calendar.DAY_OF_MONTH)
    )
}

fun monthShortName(month: Int): String = when (month) {
    1 -> "Jan"
    2 -> "Feb"
    3 -> "Mar"
    4 -> "Apr"
    5 -> "May"
    6 -> "Jun"
    7 -> "Jul"
    8 -> "Aug"
    9 -> "Sep"
    10 -> "Oct"
    11 -> "Nov"
    12 -> "Dec"
    else -> "—"
}

fun monthFullName(month: Int): String = when (month) {
    1 -> "January"
    2 -> "February"
    3 -> "March"
    4 -> "April"
    5 -> "May"
    6 -> "June"
    7 -> "July"
    8 -> "August"
    9 -> "September"
    10 -> "October"
    11 -> "November"
    12 -> "December"
    else -> "Unknown"
}

fun maxDaysInMonth(month: Int, year: Int = 2024): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (isLeapYear(year)) 29 else 28
    else -> 31
}

private fun isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

/**
 * Checks whether today (in Asia/Manila timezone) matches this user's birthday.
 * Handles Feb 29 birthdays gracefully on Feb 28 in non-leap years.
 */
fun UserProfile.isBirthdayToday(nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (birthMonth !in 1..12 || birthDay !in 1..31) return false
    val today = nowInManila(nowMillis)
    if (birthMonth.toInt() == today.month && birthDay.toInt() == today.day) return true
    if (birthMonth == 2L && birthDay == 29L && !isLeapYear(today.year) && today.month == 2 && today.day == 28) {
        return true
    }
    return false
}

fun UserProfile.hasBirthdaySet(): Boolean = birthMonth in 1..12 && birthDay in 1..31

/**
 * Privacy-safe birthday label. Birth year is NEVER shown unless showBirthYear is explicitly true
 * AND publicBirthYear > 1900.
 */
fun UserProfile.birthdayDisplayLabel(): String {
    if (!hasBirthdaySet()) return ""
    val md = "${monthFullName(birthMonth.toInt())} ${birthDay.toInt()}"
    return if (showBirthYear && publicBirthYear in 1900..2100) {
        "$md, $publicBirthYear"
    } else {
        md
    }
}

/**
 * Firestore document under /seasonal_events/{eventId} managed exclusively by the Founder.
 */
@Keep
@IgnoreExtraProperties
data class SeasonalEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val eventType: String = "CELEBRATION", // HOLIDAY, CELEBRATION, OVERRIDE
    val animationKey: String = SeasonalThemeKey.FESTIVE.name,
    val dateMonth: Long = 1L,
    val dateDay: Long = 1L,
    val dateYear: Long = 0L, // 0 = recurring every year
    val endDay: Long = 0L,   // 0 = single day (same as dateDay)
    val greetingMessage: String = "",
    val active: Boolean = true,
    val showBanner: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun SeasonalEvent.matchesDate(date: ManilaDate): Boolean {
    if (dateYear != 0L && dateYear.toInt() != date.year) return false
    if (dateMonth.toInt() != date.month) return false
    val start = dateDay.toInt().coerceIn(1, 31)
    val end = if (endDay > 0L) endDay.toInt().coerceIn(start, 31) else start
    return date.day in start..end
}

fun SeasonalEvent.dateRangeLabel(): String {
    val start = dateDay.toInt()
    val end = endDay.toInt()
    val monthName = monthShortName(dateMonth.toInt())
    val dayPart = if (end > start) "$start–$end" else "$start"
    return if (dateYear > 0L) "$monthName $dayPart, $dateYear" else "$monthName $dayPart (Yearly)"
}

data class PhilippineHoliday(
    val id: String,
    val title: String,
    val category: String, // "Regular Holiday", "Special Non-Working", "Seasonal Celebration", "Movable Holiday"
    val month: Int,
    val day: Int,
    val endDay: Int = day,
    val year: Int,
    val themeKey: SeasonalThemeKey,
    val greetingMessage: String,
    val isWholeMonthSeason: Boolean = false
) {
    fun matches(date: ManilaDate): Boolean {
        if (date.year != year || date.month != month) return false
        return date.day in day..endDay
    }

    val dateLabel: String
        get() = if (endDay > day) {
            "${monthShortName(month)} $day–$endDay, $year"
        } else {
            "${monthShortName(month)} $day, $year"
        }
}

data class ActiveCelebration(
    val key: String,
    val title: String,
    val message: String,
    val themeKey: SeasonalThemeKey,
    val isBirthday: Boolean = false,
    val isFounderCustom: Boolean = false,
    val showBanner: Boolean = true,
    val dateLabel: String = ""
)

/**
 * Anonymous Gregorian Computus algorithm for Easter Sunday.
 */
fun computeEasterSunday(year: Int): ManilaDate {
    val a = year % 19
    val b = year / 100
    val c = year % 100
    val d = b / 4
    val e = b % 4
    val f = (b + 8) / 25
    val g = (b - f + 1) / 3
    val h = (19 * a + b - d - g + 15) % 30
    val i = c / 4
    val k = c % 4
    val l = (32 + 2 * e + 2 * i - h - k) % 7
    val m = (a + 11 * h + 22 * l) / 451
    val month = (h + l - 7 * m + 114) / 31
    val day = ((h + l - 7 * m + 114) % 31) + 1
    return ManilaDate(year = year, month = month, day = day)
}

private fun addDays(date: ManilaDate, offsetDays: Int): ManilaDate {
    val cal = Calendar.getInstance(MANILA_TIME_ZONE)
    cal.set(date.year, date.month - 1, date.day, 12, 0, 0)
    cal.add(Calendar.DAY_OF_MONTH, offsetDays)
    return ManilaDate(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        day = cal.get(Calendar.DAY_OF_MONTH)
    )
}

/**
 * National Heroes Day in the Philippines: Last Monday of August.
 */
fun computeLastMondayOfAugust(year: Int): ManilaDate {
    val cal = Calendar.getInstance(MANILA_TIME_ZONE)
    cal.set(year, Calendar.AUGUST, 31, 12, 0, 0)
    while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
        cal.add(Calendar.DAY_OF_MONTH, -1)
    }
    return ManilaDate(year = year, month = 8, day = cal.get(Calendar.DAY_OF_MONTH))
}

private val CHINESE_NEW_YEAR_DATES = mapOf(
    2024 to (2 to 10),
    2025 to (1 to 29),
    2026 to (2 to 17),
    2027 to (2 to 6),
    2028 to (1 to 26),
    2029 to (2 to 13),
    2030 to (2 to 3),
    2031 to (1 to 23),
    2032 to (2 to 11),
    2033 to (1 to 31),
    2034 to (2 to 19),
    2035 to (2 to 8)
)

/**
 * Returns official fixed and movable Philippine holidays plus seasonal ANGELRYN celebrations for a given year.
 */
fun getPhilippineHolidaysForYear(year: Int): List<PhilippineHoliday> {
    val easter = computeEasterSunday(year)
    val maundyThursday = addDays(easter, -3)
    val goodFriday = addDays(easter, -2)
    val blackSaturday = addDays(easter, -1)
    val heroesDay = computeLastMondayOfAugust(year)
    val cny = CHINESE_NEW_YEAR_DATES[year]

    val list = mutableListOf(
        PhilippineHoliday(
            id = "ph_new_year_$year",
            title = "New Year's Day",
            category = "Regular Holiday",
            month = 1, day = 1, year = year,
            themeKey = SeasonalThemeKey.NEW_YEAR,
            greetingMessage = "Manigong Bagong Taon! Wishing every ANGELRYN poet fresh verses, joy, and bright beginnings in $year."
        ),
        PhilippineHoliday(
            id = "ph_valentine_$year",
            title = "Valentine's Day",
            category = "Seasonal Celebration",
            month = 2, day = 14, year = year,
            themeKey = SeasonalThemeKey.VALENTINE,
            greetingMessage = "Happy Valentine's Day! Share a poem, love letter, or warm verse with someone dear today."
        ),
        PhilippineHoliday(
            id = "ph_edsa_$year",
            title = "EDSA People Power Anniversary",
            category = "Special Working Day",
            month = 2, day = 25, year = year,
            themeKey = SeasonalThemeKey.HEROES,
            greetingMessage = "Remembering courage, unity, and the power of peaceful voices across the Philippines."
        ),
        PhilippineHoliday(
            id = "ph_maundy_thursday_$year",
            title = "Maundy Thursday",
            category = "Movable Holiday",
            month = maundyThursday.month, day = maundyThursday.day, year = year,
            themeKey = SeasonalThemeKey.HOLY_WEEK,
            greetingMessage = "A quiet Maundy Thursday of reflection, humility, and grace."
        ),
        PhilippineHoliday(
            id = "ph_good_friday_$year",
            title = "Good Friday",
            category = "Movable Holiday",
            month = goodFriday.month, day = goodFriday.day, year = year,
            themeKey = SeasonalThemeKey.HOLY_WEEK,
            greetingMessage = "May this Good Friday bring peace, reflection, and gentle words."
        ),
        PhilippineHoliday(
            id = "ph_black_saturday_$year",
            title = "Black Saturday",
            category = "Movable Holiday",
            month = blackSaturday.month, day = blackSaturday.day, year = year,
            themeKey = SeasonalThemeKey.HOLY_WEEK,
            greetingMessage = "Wishing you stillness and hope this Black Saturday."
        ),
        PhilippineHoliday(
            id = "ph_easter_$year",
            title = "Easter Sunday",
            category = "Movable Holiday",
            month = easter.month, day = easter.day, year = year,
            themeKey = SeasonalThemeKey.HOLY_WEEK,
            greetingMessage = "Happy Easter! A day of renewal, light, and hopeful poetry."
        ),
        PhilippineHoliday(
            id = "ph_kagitingan_$year",
            title = "Araw ng Kagitingan",
            category = "Regular Holiday",
            month = 4, day = 9, year = year,
            themeKey = SeasonalThemeKey.HEROES,
            greetingMessage = "Honoring the bravery and sacrifice of Filipino heroes on Araw ng Kagitingan."
        ),
        PhilippineHoliday(
            id = "ph_labor_$year",
            title = "Labor Day",
            category = "Regular Holiday",
            month = 5, day = 1, year = year,
            themeKey = SeasonalThemeKey.LABOR,
            greetingMessage = "Happy Labor Day! Celebrating the hard work and dignity of every Filipino worker."
        ),
        PhilippineHoliday(
            id = "ph_independence_$year",
            title = "Philippine Independence Day",
            category = "Regular Holiday",
            month = 6, day = 12, year = year,
            themeKey = SeasonalThemeKey.INDEPENDENCE,
            greetingMessage = "Maligayang Araw ng Kalayaan! Celebrating Filipino freedom, heritage, and voice."
        ),
        PhilippineHoliday(
            id = "ph_ninoy_aquino_$year",
            title = "Ninoy Aquino Day",
            category = "Special Non-Working",
            month = 8, day = 21, year = year,
            themeKey = SeasonalThemeKey.HEROES,
            greetingMessage = "Commemorating Ninoy Aquino Day with thoughtful words and remembrance."
        ),
        PhilippineHoliday(
            id = "ph_heroes_$year",
            title = "National Heroes Day",
            category = "Movable Holiday",
            month = heroesDay.month, day = heroesDay.day, year = year,
            themeKey = SeasonalThemeKey.HEROES,
            greetingMessage = "Saluting our known and unsung Filipino heroes this National Heroes Day."
        ),
        PhilippineHoliday(
            id = "ph_halloween_$year",
            title = "Halloween",
            category = "Seasonal Celebration",
            month = 10, day = 31, year = year,
            themeKey = SeasonalThemeKey.HALLOWEEN,
            greetingMessage = "Happy Halloween! Pen a haunting poem, midnight tale, or eerie verse tonight."
        ),
        PhilippineHoliday(
            id = "ph_all_saints_$year",
            title = "All Saints' Day (Undas)",
            category = "Special Non-Working",
            month = 11, day = 1, year = year,
            themeKey = SeasonalThemeKey.HOLY_WEEK,
            greetingMessage = "Remembering our loved ones with warmth, prayers, and timeless stories."
        ),
        PhilippineHoliday(
            id = "ph_all_souls_$year",
            title = "All Souls' Day",
            category = "Special Non-Working",
            month = 11, day = 2, year = year,
            themeKey = SeasonalThemeKey.HOLY_WEEK,
            greetingMessage = "Honoring cherished memories of departed family and friends."
        ),
        PhilippineHoliday(
            id = "ph_bonifacio_$year",
            title = "Bonifacio Day",
            category = "Regular Holiday",
            month = 11, day = 30, year = year,
            themeKey = SeasonalThemeKey.BONIFACIO,
            greetingMessage = "Saluting Gat Andres Bonifacio and the spirit of Filipino poetry and courage!"
        ),
        PhilippineHoliday(
            id = "ph_immaculate_conception_$year",
            title = "Feast of the Immaculate Conception",
            category = "Special Non-Working",
            month = 12, day = 8, year = year,
            themeKey = SeasonalThemeKey.CHRISTMAS,
            greetingMessage = "A blessed Feast of the Immaculate Conception this December season."
        ),
        PhilippineHoliday(
            id = "ph_christmas_season_$year",
            title = "Christmas Season on ANGELRYN",
            category = "Seasonal Celebration",
            month = 12, day = 1, endDay = 31, year = year,
            themeKey = SeasonalThemeKey.CHRISTMAS,
            greetingMessage = "Maligayang Pasko! Enjoy twinkling lights, gentle snow, and warm holiday verses all December.",
            isWholeMonthSeason = true
        ),
        PhilippineHoliday(
            id = "ph_christmas_day_$year",
            title = "Christmas Day",
            category = "Regular Holiday",
            month = 12, day = 25, year = year,
            themeKey = SeasonalThemeKey.CHRISTMAS,
            greetingMessage = "Maligayang Pasko! May peace, love, and light fill your home and poems today."
        ),
        PhilippineHoliday(
            id = "ph_rizal_$year",
            title = "Rizal Day",
            category = "Regular Holiday",
            month = 12, day = 30, year = year,
            themeKey = SeasonalThemeKey.RIZAL,
            greetingMessage = "Remembering Dr. Jose Rizal — reminding every ANGELRYN writer that words can move a nation."
        ),
        PhilippineHoliday(
            id = "ph_nye_$year",
            title = "New Year's Eve",
            category = "Special Non-Working",
            month = 12, day = 31, year = year,
            themeKey = SeasonalThemeKey.NEW_YEAR,
            greetingMessage = "Counting down to a brand new chapter! Cheers to every verse written this year."
        )
    )

    if (cny != null) {
        list.add(
            PhilippineHoliday(
                id = "ph_cny_$year",
                title = "Chinese New Year",
                category = "Special Non-Working",
                month = cny.first, day = cny.second, year = year,
                themeKey = SeasonalThemeKey.FESTIVE,
                greetingMessage = "Kung Hei Fat Choi! Wishing prosperity, good health, and inspired writing."
            )
        )
    }

    return list.sortedWith(compareBy({ it.month }, { it.day }, { it.isWholeMonthSeason }))
}

/**
 * Resolves the highest-priority active celebration for today (Asia/Manila):
 * 1. User's actual birthday (only on exact month/day)
 * 2. Active Founder OVERRIDE event matching today (or disabled override)
 * 3. Active Founder CUSTOM/HOLIDAY event matching today
 * 4. Specific Philippine official holiday matching today (non-whole-month first)
 * 5. Whole-month December Christmas lights & snow season
 */
fun resolveActiveSeasonalCelebration(
    nowMillis: Long = System.currentTimeMillis(),
    founderEvents: List<SeasonalEvent> = emptyList(),
    currentUser: UserProfile? = null
): ActiveCelebration? {
    val today = nowInManila(nowMillis)

    // 1. User's own birthday always celebrates brightly on the exact day.
    if (currentUser != null && currentUser.isBirthdayToday(nowMillis)) {
        val name = currentUser.displayName.ifBlank { "Poet" }
        return ActiveCelebration(
            key = "birthday_${currentUser.userId}_${today.dateKey}",
            title = "Happy Birthday, $name! 🎂",
            message = "ANGELRYN wishes you a year filled with love, inspiration, and unforgettable verses.",
            themeKey = SeasonalThemeKey.BIRTHDAY,
            isBirthday = true,
            dateLabel = today.monthDayLabel
        )
    }

    // 2. Founder override or custom event matching today.
    val matchingFounderEvents = founderEvents.filter { it.matchesDate(today) }
    val disableOverride = matchingFounderEvents.firstOrNull {
        !it.active && it.eventType == "OVERRIDE"
    }
    val activeFounderEvent = matchingFounderEvents
        .filter { it.active }
        .sortedByDescending { if (it.eventType == "OVERRIDE") 2 else 1 }
        .firstOrNull()

    if (activeFounderEvent != null) {
        return ActiveCelebration(
            key = "founder_${activeFounderEvent.id}_${today.dateKey}",
            title = activeFounderEvent.title,
            message = activeFounderEvent.greetingMessage.ifBlank {
                "Celebrating ${activeFounderEvent.title} together on ANGELRYN!"
            },
            themeKey = SeasonalThemeKey.fromRaw(activeFounderEvent.animationKey),
            isFounderCustom = true,
            showBanner = activeFounderEvent.showBanner,
            dateLabel = activeFounderEvent.dateRangeLabel()
        )
    }
    if (disableOverride != null) {
        return null
    }

    // 3. Official Philippine Holiday (exact day first, then December whole-month Christmas season).
    val holidays = getPhilippineHolidaysForYear(today.year).filter { it.matches(today) }
    val picked = holidays.firstOrNull { !it.isWholeMonthSeason } ?: holidays.firstOrNull()
    return picked?.let { h ->
        ActiveCelebration(
            key = "${h.id}_${today.dateKey}",
            title = h.title,
            message = h.greetingMessage,
            themeKey = h.themeKey,
            dateLabel = h.dateLabel
        )
    }
}
