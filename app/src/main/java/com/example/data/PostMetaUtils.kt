package com.example.data

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class DetectedLanguage(
    val code: String,
    val label: String,
    val flag: String
)

private val TAGALOG_WORDS = setOf(
    "ang", "mga", "nang", "kung", "pero", "kasi", "hindi", "ako", "ikaw", "siya",
    "tayo", "kami", "kayo", "sila", "yung", "iyong", "aming", "ating", "kanilang",
    "para", "dahil", "kapag", "bawat", "lahat", "walang", "meron", "mayroon",
    "mahal", "puso", "luha", "saya", "lungkot", "gabi", "araw", "mundo", "buhay",
    "pangarap", "pag-ibig", "paalam", "salamat", "kumusta", "kamusta", "naman",
    "talaga", "lang", "lamang", "dito", "diyan", "doon", "noon", "ngayon", "bukas",
    "habang", "kahit", "bago", "tapos", "sana", "bakit", "paano", "saan", "sino",
    "pwede", "puwede", "gusto", "kailangan", "wag", "huwag", "mo", "ko", "niya",
    "natin", "namin", "nila", "ito", "iyan", "iyon", "din", "rin", "daw", "raw",
    "pala", "muna", "uli", "ulit", "nga", "ba", "po", "opo", "tula", "salita"
)

private val ENGLISH_WORDS = setOf(
    "the", "and", "that", "have", "for", "not", "with", "you", "this", "but",
    "his", "from", "they", "say", "her", "she", "will", "one", "all", "would",
    "there", "their", "what", "out", "about", "who", "get", "which", "when",
    "make", "can", "like", "time", "just", "know", "take", "into", "your",
    "some", "could", "them", "other", "than", "then", "now", "only", "come",
    "its", "over", "also", "back", "after", "use", "two", "how", "our", "work",
    "first", "well", "way", "even", "new", "want", "because", "any", "these",
    "give", "most", "heart", "love", "night", "light", "world", "life", "dream",
    "silence", "memories", "always", "never", "still", "where", "through", "every",
    "was", "were", "are", "is", "been", "being", "my", "me", "we", "our"
)

private val ILOCANO_WORDS = setOf(
    "iti", "ti", "dagiti", "ken", "nga", "saan", "wen", "siak", "sika", "isu",
    "tayo", "kami", "dagitoy", "daytoy", "dayta", "ay-ayat", "biag", "pusok",
    "agnanayon", "naimbag", "rabii", "aldaw", "bigat", "agbiag", "adda", "awan",
    "kasta", "apay", "kasano", "sadino", "sino", "laeng", "met", "pay", "ngem",
    "gapu", "tapno", "agymantayo", "agyamanak"
)

private val CEBUANO_WORDS = setOf(
    "ug", "ang", "sa", "mga", "dili", "kaayo", "nimo", "nako", "niya", "nato",
    "namo", "nila", "kini", "kana", "kadto", "gugma", "kasingkasing", "kinabuhi",
    "maayong", "gabii", "buntag", "hapon", "salamat", "palihug", "ngano", "unsaon",
    "asa", "kinsa", "unsa", "gani", "gyud", "jud", "lang", "ra", "man", "bitaw",
    "wala", "naa", "aduna", "pwede", "ganahan", "bahin", "kay"
)

private val SPANISH_WORDS = setOf(
    "el", "la", "los", "las", "un", "una", "unos", "unas", "del", "por", "para",
    "con", "sin", "sobre", "entre", "pero", "porque", "como", "cuando", "donde",
    "quien", "que", "esta", "este", "estos", "estas", "ese", "esa", "muy", "más",
    "corazón", "amor", "vida", "noche", "siempre", "nunca", "todo", "todos",
    "gracias", "hola", "adiós", "también", "solo", "hasta", "desde"
)

private val FRENCH_WORDS = setOf(
    "le", "la", "les", "des", "une", "dans", "pour", "avec", "sur", "sous",
    "mais", "donc", "car", "comme", "quand", "où", "qui", "que", "quoi",
    "est", "sont", "été", "avoir", "être", "toujours", "jamais", "coeur",
    "cœur", "amour", "nuit", "vie", "merci", "bonjour", "très", "plus", "sans"
)

private val INDONESIAN_WORDS = setOf(
    "yang", "dan", "di", "ke", "dari", "tidak", "bukan", "saya", "aku", "kamu",
    "dia", "kita", "kami", "mereka", "ini", "itu", "dengan", "untuk", "pada",
    "karena", "tetapi", "tapi", "jika", "kalau", "sudah", "belum", "akan",
    "bisa", "boleh", "cinta", "hati", "hidup", "malam", "terima", "kasih"
)

/**
 * Lightweight, offline-safe language detector using Unicode script ranges and common stopwords.
 */
fun detectPostLanguage(text: String): DetectedLanguage {
    val clean = text.trim()
    if (clean.length < 2) return DetectedLanguage("und", "Text", "🌐")

    var hangul = 0
    var hiraganaKatakana = 0
    var han = 0
    var arabic = 0
    var cyrillic = 0
    var thai = 0
    var devanagari = 0

    for (ch in clean) {
        val code = ch.code
        when {
            code in 0xAC00..0xD7AF || code in 0x1100..0x11FF || code in 0x3130..0x318F -> hangul++
            code in 0x3040..0x30FF || code in 0x31F0..0x31FF -> hiraganaKatakana++
            code in 0x4E00..0x9FFF -> han++
            code in 0x0600..0x06FF -> arabic++
            code in 0x0400..0x04FF -> cyrillic++
            code in 0x0E00..0x0E7F -> thai++
            code in 0x0900..0x097F -> devanagari++
        }
    }

    if (hangul >= 2) return DetectedLanguage("ko", "Korean", "🇰🇷")
    if (hiraganaKatakana >= 2) return DetectedLanguage("ja", "Japanese", "🇯🇵")
    if (han >= 2 && hiraganaKatakana == 0) return DetectedLanguage("zh", "Chinese", "🇨🇳")
    if (arabic >= 3) return DetectedLanguage("ar", "Arabic", "🇸🇦")
    if (cyrillic >= 3) return DetectedLanguage("ru", "Russian", "🇷🇺")
    if (thai >= 3) return DetectedLanguage("th", "Thai", "🇹🇭")
    if (devanagari >= 3) return DetectedLanguage("hi", "Hindi", "🇮🇳")

    val tokens = clean.lowercase(Locale.ROOT)
        .split(Regex("[^\\p{L}'-]+"))
        .filter { it.length >= 2 }

    if (tokens.isEmpty()) return DetectedLanguage("en", "English", "🌐")

    var tlScore = 0
    var enScore = 0
    var iloScore = 0
    var cebScore = 0
    var esScore = 0
    var frScore = 0
    var idScore = 0

    for (t in tokens) {
        if (t in TAGALOG_WORDS) tlScore += 2
        if (t in ENGLISH_WORDS) enScore += 2
        if (t in ILOCANO_WORDS) iloScore += 3
        if (t in CEBUANO_WORDS) cebScore += 2
        if (t in SPANISH_WORDS) esScore += 2
        if (t in FRENCH_WORDS) frScore += 2
        if (t in INDONESIAN_WORDS) idScore += 2
    }

    // Check distinctive Spanish / French diacritics
    if (clean.contains('ñ', ignoreCase = true) || clean.contains('¿') || clean.contains('¡')) esScore += 3
    if (clean.contains("ç") || clean.contains("œ")) frScore += 3

    // Disambiguate Taglish / Tagalog vs English
    if (tlScore >= 4 && enScore >= 4 && tlScore.toDouble() / enScore.toDouble() in 0.45..2.2) {
        return DetectedLanguage("tl-en", "Taglish", "🇵🇭")
    }

    val candidates = listOf(
        Triple(iloScore, DetectedLanguage("ilo", "Ilocano", "🇵🇭"), 3),
        Triple(cebScore, DetectedLanguage("ceb", "Cebuano", "🇵🇭"), 4),
        Triple(tlScore, DetectedLanguage("tl", "Tagalog", "🇵🇭"), 2),
        Triple(esScore, DetectedLanguage("es", "Spanish", "🇪🇸"), 3),
        Triple(frScore, DetectedLanguage("fr", "French", "🇫🇷"), 3),
        Triple(idScore, DetectedLanguage("id", "Indonesian", "🇮🇩"), 3),
        Triple(enScore, DetectedLanguage("en", "English", "🇺🇸"), 2)
    )
    val best = candidates.filter { it.first >= it.third }.maxByOrNull { it.first }
    return best?.second ?: DetectedLanguage("en", "English", "🌐")
}

/**
 * Formats a post timestamp so the exact calendar date is ALWAYS visible alongside relative time.
 * Example: "5m ago • Dec 21, 2026" or "Dec 19, 2026 • 8:40 PM".
 */
fun formatPostDateLabel(
    timestamp: Timestamp?,
    nowMillis: Long = System.currentTimeMillis()
): String {
    if (timestamp == null) return "Just now"
    val tsMs = timestamp.toDate().time
    val diffMs = (nowMillis - tsMs).coerceAtLeast(0L)
    val diffMin = diffMs / 60_000L
    val diffHr = diffMin / 60L
    val tz = TimeZone.getTimeZone("Asia/Manila")
    val dateFmt = SimpleDateFormat("MMM d, yyyy", Locale.US).apply { timeZone = tz }
    val timeFmt = SimpleDateFormat("h:mm a", Locale.US).apply { timeZone = tz }
    val dateStr = dateFmt.format(Date(tsMs))
    val timeStr = timeFmt.format(Date(tsMs))

    return when {
        diffMin < 1L -> "Just now • $dateStr • $timeStr"
        diffMin < 60L -> "${diffMin}m ago • $dateStr • $timeStr"
        diffHr < 24L -> "${diffHr}h ago • $dateStr • $timeStr"
        else -> "$dateStr • $timeStr"
    }
}
