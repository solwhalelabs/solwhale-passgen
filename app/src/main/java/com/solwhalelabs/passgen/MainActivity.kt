package com.solwhalelabs.passgen

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.solwhalelabs.passgen.core.PassphraseGenerator
import com.solwhalelabs.passgen.ui.PassGenApp
import com.solwhalelabs.passgen.ui.PassGenTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Block screenshots by default (FLAG_SECURE on).
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
        )
        val wordlist = PassphraseGenerator.parseWordlist(
            assets.open("wordlist.txt").bufferedReader().use { it.readText() }
        )
        setContent {
            PassGenTheme {
                PassGenApp(
                    words = wordlist,
                    onCopy = ::copyToClipboard,
                    onWipeClipboard = ::wipeClipboard,
                    onClipboardMatches = ::clipboardMatches,
                    onSetScreenshotBlock = ::setScreenshotBlock,
                )
            }
        }
    }

    fun clipboard(): ClipboardManager =
        getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    /** Copies text and marks the clip as sensitive on Android 13+ so it is hidden in clipboard previews. */
    fun copyToClipboard(text: String) {
        val clip = ClipData.newPlainText("SolWhale PassGen", text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard().setPrimaryClip(clip)
    }

    fun clipboardMatches(text: String): Boolean {
        val cm = clipboard()
        if (!cm.hasPrimaryClip()) return false
        val clip = cm.primaryClip ?: return false
        if (clip.itemCount == 0) return false
        return clip.getItemAt(0).coerceToText(this)?.toString() == text
    }

    /** Clears the clipboard only if it still holds the value this app copied. */
    fun wipeClipboard(text: String) {
        if (!clipboardMatches(text)) return
        val cm = clipboard()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            cm.clearPrimaryClip()
        } else {
            cm.setPrimaryClip(ClipData.newPlainText("", ""))
        }
    }

    fun setScreenshotBlock(enabled: Boolean) {
        if (enabled) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
