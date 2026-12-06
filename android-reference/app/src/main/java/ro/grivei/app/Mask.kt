package ro.grivei.app

object Mask {
    private val iban = Regex("""\bRO\d{2}\s?[A-Z]{4}(?:\s?[A-Z0-9]{4}){4}\b""", RegexOption.IGNORE_CASE)
    private val card = Regex("""\b\d{4}[ -]?\d{4}[ -]?\d{4}[ -]?\d{4}(?:[ -]?\d{1,3})?\b""")
    private val cnp = Regex("""\b[1-8]\d{12}\b""")
    private val mobile = Regex("""(?:\+40|0040|\b0)\s?7\d{2}[\s.-]?\d{3}[\s.-]?\d{3}\b""")
    private val fixed = Regex("""(?:\+40|0040|\b0)\s?[23]\d{1,2}[\s.-]?\d{3}[\s.-]?\d{3,4}\b""")
    private val email = Regex("""\b[\w.+-]+@([\w-]+\.[\w.-]+)""")

    fun apply(text: String): String {
        var t = iban.replace(text, "[IBAN]")
        t = card.replace(t, "[CARD]")
        t = cnp.replace(t, "[CNP]")
        t = mobile.replace(t, "[TELEFON]")
        t = fixed.replace(t, "[TELEFON]")
        t = email.replace(t) { "[utilizator]@" + it.groupValues[1] }
        return t
    }
}
