package com.personallife.app.core.data.you

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri

private fun Activity.tryLaunch(intent: Intent?): Boolean {
    if (intent == null) return false
    return try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

private fun web(url: String): Intent? {
    val uri = Uri.parse(url)
    if (uri.scheme != "https" || uri.host.isNullOrBlank()) return null
    return Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
}

fun Activity.launchShortcut(app: QuickApp): Boolean {
    if (!app.packageName.matches(Regex("[a-zA-Z0-9_.]+"))) return false
    if (tryLaunch(packageManager.getLaunchIntentForPackage(app.packageName))) return true
    // A removed package must not redirect a stale shortcut to a store or browser.
    try { packageManager.getApplicationInfo(app.packageName, 0) }
    catch (_: android.content.pm.PackageManager.NameNotFoundException) { return false }
    val link = app.deepLink?.let(Uri::parse)
    if (link?.scheme != null && link.scheme !in listOf("file", "content", "intent", "javascript")) {
        val intent = Intent(Intent.ACTION_VIEW, link).setPackage(app.packageName)
            .addCategory(Intent.CATEGORY_BROWSABLE)
        if (tryLaunch(intent)) return true
    }
    return tryLaunch(app.fallbackUrl?.let(::web)) ||
        tryLaunch(web("https://play.google.com/store/apps/details?id=${app.packageName}"))
}

fun Activity.openChat(contact: FavoriteContact): Boolean {
    val handle = contact.address.trim().removePrefix("@").removePrefix("+")
    val url = when (contact.messenger) {
        Messenger.WHATSAPP -> if (handle.matches(Regex("[0-9]{6,15}"))) "https://wa.me/$handle" else return false
        Messenger.TELEGRAM -> if (handle.matches(Regex("[A-Za-z0-9_]{5,32}"))) "https://t.me/$handle" else return false
    }
    return tryLaunch(web(url))
}
