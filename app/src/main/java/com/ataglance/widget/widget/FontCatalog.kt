package com.ataglance.widget.widget

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.FontRes
import androidx.core.content.res.ResourcesCompat
import com.ataglance.widget.R
import com.ataglance.widget.data.FontChoice
import java.util.concurrent.ConcurrentHashMap

object FontCatalog {

    @FontRes
    fun fontRes(key: String): Int = when (key) {
        FontChoice.SPACE_GROTESK.key -> R.font.space_grotesk
        FontChoice.INTER.key -> R.font.inter
        FontChoice.ROBOTO.key -> R.font.roboto_flex
        FontChoice.SEGOE_UI.key -> R.font.segoe_ui
        else -> R.font.google_sans_flex
    }

    private val cache = ConcurrentHashMap<String, Typeface>()

    /**
     * Loads the chosen font in this app's process.
     *
     * A launcher inflates widget layouts in a restricted context, and Android
     * ignores app font resources there. Widget text is therefore drawn into
     * bitmaps here with this Typeface.
     */
    fun typeface(context: Context, key: String, weight: Int = 400): Typeface {
        return cache.getOrPut("$key-$weight") {
            val base = ResourcesCompat.getFont(context, fontRes(key)) ?: Typeface.DEFAULT
            if (weight >= 600) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    Typeface.create(base, weight, false)
                } else {
                    Typeface.create(base, Typeface.BOLD)
                }
            } else {
                base
            }
        }
    }
}
