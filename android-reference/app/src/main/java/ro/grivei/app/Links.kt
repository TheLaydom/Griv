package ro.grivei.app

object Links {
    data class Result(val notes: List<String>, val score: Int)

    private val official = listOf(
        "bancatransilvania.ro", "bt.ro", "bcr.ro", "brd.ro", "ing.ro", "raiffeisen.ro", "cec.ro", "unicredit.ro",
        "anaf.ro", "gov.ro", "posta-romana.ro", "fancourier.ro", "sameday.ro", "cargus.ro", "dpd.ro", "gls-romania.ro",
        "emag.ro", "olx.ro", "revolut.com", "enel.ro", "eon.ro", "digi.ro", "orange.ro", "vodafone.ro", "google.com"
    )
    private val brands = listOf(
        "bancatransilvania", "transilvania", "bcr", "brd", "raiffeisen", "revolut", "anaf", "posta", "fancourier",
        "sameday", "cargus", "dpd", "emag", "olx", "enel", "orange", "vodafone", "politia", "ghiseul"
    )
    private val shorteners = setOf("bit.ly", "tinyurl.com", "t.ly", "cutt.ly", "is.gd", "rb.gy", "shorturl.at", "goo.gl", "t.co", "ow.ly")
    private val riskyTld = setOf("top", "xyz", "info", "site", "online", "click", "icu", "live", "shop", "buzz", "rest", "cfd", "sbs", "vip", "cc", "tk")
    private val urlRx = Regex("""(?i)\b((?:https?://)?(?:[a-z0-9-]+\.)+[a-z]{2,}(?:/[^\s]*)?)""")

    fun hosts(text: String): List<String> = urlRx.findAll(text)
        .filter { m -> m.range.first == 0 || text[m.range.first - 1] != '@' }
        .map { it.value.lowercase().removePrefix("http://").removePrefix("https://").substringBefore('/').removePrefix("www.") }
        .filter { it.contains('.') && !it.matches(Regex("""[\d.]+""")) }
        .distinct()
        .toList()

    fun analyze(text: String): Result {
        val notes = mutableListOf<String>()
        var score = 0
        for (h in hosts(text)) {
            val isOfficial = official.any { h == it || h.endsWith(".$it") }
            if (isOfficial) {
                notes += "$h este un site oficial."
                continue
            }
            val labels = h.split('.')
            val tld = labels.last()
            val brand = brands.firstOrNull { b -> labels.dropLast(1).any { l -> if (b.length <= 3) l == b || l.startsWith("$b-") || l.endsWith("-$b") else l.contains(b) } }
            when {
                h in shorteners -> { notes += "$h este un link scurtat care ascunde adresa reală."; score += 2 }
                h.startsWith("xn--") || h.contains(".xn--") -> { notes += "$h folosește litere care imită alte litere."; score += 3 }
                brand != null -> { notes += "$h folosește numele „$brand” dar nu este site-ul oficial."; score += 3 }
                tld in riskyTld -> { notes += "$h are o terminație folosită des de escroci (.$tld)."; score += 2 }
                h.count { it == '-' } >= 2 -> { notes += "$h are o adresă neobișnuită."; score += 1 }
                else -> notes += "$h nu este pe lista site-urilor oficiale cunoscute."
            }
        }
        return Result(notes, score)
    }
}
