package com.chate.thesis

enum class EnrollmentLanguage(
    val id: String,
    val displayName: String,
) {
    ENGLISH("english", "English"),
    TAGALOG("tagalog", "Tagalog"),
    HILIGAYNON("hiligaynon", "Hiligaynon / Ilonggo"),
    AKLANON("aklanon", "Aklanon"),
    ;

    companion object {
        fun fromId(id: String?): EnrollmentLanguage {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ENGLISH
        }
    }
}

object EnrollmentWordBanks {
    private val englishWords =
        listOf(
            "the", "be", "to", "of", "and", "a", "in", "that", "have", "it",
            "for", "not", "on", "with", "he", "as", "you", "do", "at", "this",
            "but", "his", "by", "from", "they", "we", "say", "her", "she", "or",
            "an", "will", "my", "one", "all", "would", "there", "their", "what",
            "so", "up", "out", "if", "about", "who", "get", "which", "go", "me",
            "when", "make", "can", "like", "time", "no", "just", "him", "know",
            "take", "people", "into", "year", "your", "good", "some", "could",
            "them", "see", "other", "than", "then", "now", "look", "only", "come",
            "its", "over", "think", "also", "back", "after", "use", "two", "how",
            "our", "work", "first", "well", "way", "even", "new", "want", "because",
            "any", "these", "give", "day", "most", "us", "system", "secure", "device",
            "keystroke", "rhythm", "cadence", "behavior", "typing", "biometric", "protect",
            "speed", "focus", "finger", "hand", "input", "sensor", "model", "pattern",
        )

    private val tagalogWords =
        listOf(
            "ang", "mga", "ako", "ikaw", "siya", "tayo", "kami", "sila", "ito", "iyan",
            "doon", "dito", "bahay", "araw", "gabi", "umaga", "hapon", "tubig", "pagkain", "kaibigan",
            "pamilya", "trabaho", "eskwela", "bayan", "daan", "oras", "panahon", "buhay", "puso", "isip",
            "kamay", "mata", "salamat", "mabuti", "masaya", "maganda", "mabilis", "mabagal", "malaki", "maliit",
            "bago", "luma", "tama", "mali", "oo", "hindi", "pwede", "kailangan", "gusto", "alam",
            "sabi", "tingin", "lakad", "takbo", "kain", "inom", "tulog", "gising", "basa", "sulat",
            "gawa", "bigay", "kuha", "punta", "balik", "sama", "tulong", "hintay", "simula", "tapos",
            "palagi", "ngayon", "bukas", "kahapon", "saan", "kailan", "bakit", "paano", "sino", "ano",
            "mahal", "ingat", "tahan", "pasok", "labas", "upo", "tayoan", "bantay", "aral", "laro",
        )

    private val hiligaynonWords =
        listOf(
            "ang", "mga", "ako", "ikaw", "siya", "kita", "kami", "sila", "ini", "ina",
            "didto", "diri", "balay", "adlaw", "gabii", "aga", "hapon", "tubig", "pagkaon", "abyan",
            "pamilya", "obra", "eskwela", "banwa", "dalan", "oras", "tiempo", "kabuhi", "tagipusuon", "huna",
            "kamot", "mata", "salamat", "maayo", "malipayon", "matahom", "dasig", "hinay", "dako", "gamay",
            "bagong", "daan", "husto", "sala", "huo", "indi", "pwede", "kinahanglan", "luyag", "kabalo",
            "hambal", "lantaw", "lakat", "dalagan", "kaon", "inom", "tulog", "bugtaw", "basa", "sulat",
            "ubra", "hatag", "kuha", "kadto", "balik", "upod", "bulig", "hulat", "sugod", "tapos",
            "pirme", "subong", "buwas", "kahapon", "diin", "sanoh", "ngaa", "paano", "sinoh", "ano",
            "manami", "kanami", "namit", "palangga", "bantay", "tulok", "pungko", "tindog", "sulod", "gwa",
        )

    private val aklanonWords =
        listOf(
            "ro", "nga", "ako", "ikaw", "imaw", "kita", "kami", "sanda", "raya", "rona",
            "idto", "iya", "baeay", "adlaw", "gabii", "agahon", "hapon", "tubi", "pagkaon", "amigo",
            "pamilya", "obra", "eskwela", "banwa", "daean", "oras", "tiempo", "kabuhi", "tagipusuon", "isip",
            "alima", "mata", "salamat", "mayad", "kasadya", "gwapa", "madasig", "mahinay", "bahoe", "maisut",
            "bago", "daan", "tama", "saea", "huo", "bukon", "pwede", "kinahangean", "gusto", "sayod",
            "hambae", "tanaw", "panaw", "daeagan", "kaon", "inom", "tueog", "bugtaw", "basa", "sueat",
            "bueig", "tao", "buoe", "adto", "balik", "iba", "hueat", "umpisa", "tapos", "pirme",
            "makaron", "hinaga", "kahapon", "siin", "sanoh", "haman", "paalin", "sinoh", "ano", "namit",
            "palangga", "bantay", "pungko", "tindog", "sueod", "gowa", "eamig", "eapit", "eayo", "uean",
        )

    fun wordsFor(language: EnrollmentLanguage): List<String> {
        return when (language) {
            EnrollmentLanguage.ENGLISH -> englishWords
            EnrollmentLanguage.TAGALOG -> tagalogWords
            EnrollmentLanguage.HILIGAYNON -> hiligaynonWords
            EnrollmentLanguage.AKLANON -> aklanonWords
        }
    }
}
