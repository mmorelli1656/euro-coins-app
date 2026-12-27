package com.michele.eurocoins.text

/** Un numero già scritto all'inglese ("1,936.27", "12.5"): in italiano punto e virgola si scambiano ("1.936,27", "12,5"). */
fun localDecimals(plain: String): String =
    if (!Texts.isItalian) plain
    else plain.map { if (it == '.') ',' else if (it == ',') '.' else it }.joinToString("")

/** Una somma in euro: "€12.50" in inglese, "12,50 €" in italiano (con lo spazio che non va a capo). */
fun formatEuro(cents: Long): String {
    val amount = localDecimals("${cents / 100}.${(cents % 100).toString().padStart(2, '0')}")
    return if (Texts.isItalian) "$amount\u00A0€" else "€$amount"
}

/** Una somma arrotondata all'euro, dove i centesimi non ci stanno: "€13" in inglese, "13 €" in italiano. */
fun formatWholeEuro(cents: Long): String {
    val amount = (cents + 50) / 100
    return if (Texts.isItalian) "$amount\u00A0€" else "€$amount"
}

/** Un numero d'ordine: "12th" e "21st" in inglese, "12°" in italiano. */
fun ordinal(number: Int): String {
    if (Texts.isItalian) return "$number°"
    val suffix = when {
        number % 100 in 11..13 -> "th"
        number % 10 == 1 -> "st"
        number % 10 == 2 -> "nd"
        number % 10 == 3 -> "rd"
        else -> "th"
    }
    return "$number$suffix"
}
