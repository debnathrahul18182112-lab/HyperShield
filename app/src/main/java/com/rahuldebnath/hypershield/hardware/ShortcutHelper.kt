package com.rahuldebnath.hypershield.hardware

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R

object ShortcutHelper {
    const val EXTRA_OPEN_ROUTE = "open_route"
    const val ROUTE_VALUE_FPS_TURBO = "fps_turbo"
    const val SHORTCUT_ID_GAME_TURBO = "fps_turbo_home_v2"

    private const val SHORTCUT_LABEL = "FPS Turbo"
    private const val ADAPTIVE_ICON_SIZE_PX = 216
    private const val XIAOMI_PIN_HINT_TOAST =
        "Shortcut requested — on Xiaomi/HyperOS, enable 'Home screen shortcuts' in App Info if it doesn't appear"

    fun pinFpsTurboShortcut(context: Context) {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_OPEN_ROUTE, ROUTE_VALUE_FPS_TURBO)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }

        val shortcutInfo = ShortcutInfoCompat.Builder(context, SHORTCUT_ID_GAME_TURBO)
            .setShortLabel(SHORTCUT_LABEL)
            .setLongLabel(SHORTCUT_LABEL)
            .setIcon(buildAdaptiveShortcutIcon(context))
            .setIntent(launchIntent)
            .build()

        val supported = try {
            ShortcutManagerCompat.isRequestPinShortcutSupported(context)
        } catch (_: Exception) {
            false
        }

        if (!supported) {
            Toast.makeText(
                context,
                "Your launcher doesn't support pinned shortcuts — enable 'Home screen shortcuts' in App Info if on Xiaomi/HyperOS",
                Toast.LENGTH_LONG,
            ).show()
            return
        }

        try {
            ShortcutManagerCompat.requestPinShortcut(context, shortcutInfo, null)
            Toast.makeText(context, XIAOMI_PIN_HINT_TOAST, Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Unable to request Home screen shortcut on this launcher.",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    /**
     * Renders our 108dp adaptive-proportioned vector drawable into a crisp adaptive bitmap so
     * MIUI/HyperOS/Samsung/Pixel launchers mask it edge-to-edge without tiny badge clipping.
     */
    private fun buildAdaptiveShortcutIcon(context: Context): IconCompat {
        return try {
            val drawable = ContextCompat.getDrawable(context, R.drawable.ic_fps_turbo_shortcut)
                ?: return IconCompat.createWithResource(context, R.drawable.ic_fps_turbo_shortcut)
            val bitmap = Bitmap.createBitmap(
                ADAPTIVE_ICON_SIZE_PX,
                ADAPTIVE_ICON_SIZE_PX,
                Bitmap.Config.ARGB_8888,
            )
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            IconCompat.createWithAdaptiveBitmap(bitmap)
        } catch (_: Exception) {
            IconCompat.createWithResource(context, R.drawable.ic_fps_turbo_shortcut)
        }
    }
}
