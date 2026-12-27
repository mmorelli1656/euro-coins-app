package com.michele.eurocoins.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Apre [url] nel browser. Senza un browser sul telefono (raro, ma si può disattivare) non succede niente: mai un crash. */
internal fun Context.openWebPage(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
    }
}
