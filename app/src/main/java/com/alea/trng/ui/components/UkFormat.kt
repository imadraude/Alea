package com.alea.trng.ui.components

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import java.util.Locale

val UkLocale: Locale = Locale.forLanguageTag("uk-UA")

/**
 * Ukrainian plural form helper:
 *  - one:   1, 21, 31...   (e.g. "монета", "команда", "позиція")
 *  - few:   2-4, 22-24...  (e.g. "монети", "команди", "позиції")
 *  - many:  0, 5-20, 25... (e.g. "монет", "команд", "позицій")
 */
fun ukPlural(count: Int, one: String, few: String, many: String): String {
    val absCount = kotlin.math.abs(count) % 100
    val mod10 = absCount % 10
    return when {
        absCount in 11..19 -> many
        mod10 == 1 -> one
        mod10 in 2..4 -> few
        else -> many
    }
}

fun ukCount(count: Int, one: String, few: String, many: String): String =
    "$count ${ukPlural(count, one, few, many)}"

/**
 * Copies text using platform ClipboardManager without deprecated LocalClipboardManager.
 * Sets EXTRA_IS_SENSITIVE on Android 13+ when copying passwords or keys so the OS
 * overlay does not reveal the secret on screen.
 */
fun copyToClipboard(
    context: Context,
    label: String,
    text: String,
    sensitive: Boolean = false
) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val clip = ClipData.newPlainText(label, text)
    if (sensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    cm.setPrimaryClip(clip)
}

fun formatUk(pattern: String, vararg args: Any?): String =
    String.format(UkLocale, pattern, *args)
