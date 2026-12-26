package com.michele.eurocoins.text

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/**
 * Una frase delle risorse con le parti in evidenza tra `**` ("**94** of 616"): così ogni lingua mette l'evidenza dove le serve,
 * mentre una frase montata a pezzi nel codice fisserebbe l'ordine delle parole inglese.
 */
fun markedText(text: String, style: SpanStyle = SpanStyle(fontWeight = FontWeight.Bold)): AnnotatedString =
    buildAnnotatedString {
        text.split("**").forEachIndexed { i, part ->
            if (i % 2 == 0) append(part) else withStyle(style) { append(part) }
        }
    }
