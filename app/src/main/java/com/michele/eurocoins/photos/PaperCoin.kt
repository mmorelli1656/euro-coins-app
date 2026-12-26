package com.michele.eurocoins.photos

/**
 * Dove sta la moneta in una foto su un foglio bianco (quelle del CFN, 450x559 con la moneta di ~330). [disc] vero = sotto c'è
 * altro che non è foglio (la Marconi 2024 poggia su un pavimento grigio con il riflesso): va tenuto solo il cerchio.
 */
internal data class PaperCoin(val left: Int, val top: Int, val width: Int, val height: Int, val disc: Boolean)

/** Da qui in su, su tutti e tre i canali, è foglio: il riquadro attorno alle monete è quasi bianco, non bianco. */
private const val PAPER = 245

/** Una moneta tonda non è più alta che larga di così (le foto CFN arrivano al 2,5%): oltre, sotto c'è il pavimento. */
private const val ROUND = 1.06f

/** Meno pixel di fila di così sono un granello, non il bordo della moneta. */
private const val SPECK = 3

private fun isPaper(argb: Int): Boolean =
    (argb ushr 24) and 0xFF < 32 || ((argb ushr 16) and 0xFF >= PAPER && (argb ushr 8) and 0xFF >= PAPER && argb and 0xFF >= PAPER)

/**
 * Scende dalla cima della moneta e tiene la riga più larga, che è il diametro: ci si ferma a metà altezza, prima di un
 * eventuale pavimento. Null se non c'è niente, o se la moneta non sta tutta nella foto.
 */
internal fun findPaperCoin(pixels: IntArray, width: Int, height: Int): PaperCoin? {
    val few = maxOf(2, width / 100) // meno pixel di così sono rumore del jpeg
    var top = -1
    var left = 0
    var diameter = 0
    for (y in 0 until height) {
        val row = y * width
        var first = -1
        var last = -1
        var count = 0
        var run = 0
        for (x in 0 until width) {
            if (isPaper(pixels[row + x])) {
                run = 0
                continue
            }
            count++
            // Un granello isolato sul foglio non allarga la moneta.
            if (++run < SPECK) continue
            if (first < 0) first = x - SPECK + 1
            last = x
        }
        if (count < few || first < 0) continue
        if (top < 0) top = y
        if (y - top > diameter / 2f * ROUND + 1) break
        if (last - first + 1 > diameter) {
            diameter = last - first + 1
            left = first
        }
    }
    if (top < 0 || diameter < 2 || top + diameter > height) return null
    val bottom = (height - 1 downTo top).first { y -> (0 until width).count { !isPaper(pixels[y * width + it]) } >= few } + 1
    val tall = bottom - top
    return if (tall <= diameter * ROUND) PaperCoin(left, top, diameter, tall, disc = false) else PaperCoin(left, top, diameter, diameter, disc = true)
}
