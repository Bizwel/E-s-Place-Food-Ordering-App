package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

enum class BrandLogoPreset(
    val key: String,
    val label: String,
    val drawableRes: Int
) {
    EMBLEM("emblem", "Royal Emblem", R.drawable.img_app_icon),
    FEAST("feast", "Royal Feast", R.drawable.img_hero_banner),
    JOLLOF("jollof", "Jollof Bowl", R.drawable.img_food_jollof),
    EGUSI("egusi", "Egusi Pot", R.drawable.img_food_egusi),
    GRILL("grill", "Suya Grill", R.drawable.img_food_grill);

    companion object {
        fun fromKey(key: String?): BrandLogoPreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: EMBLEM
    }
}

data class CachedBranding(
    val appName: String,
    val logoKey: String,
    val logoUrl: String
)

object BrandBrandingCache {
    private const val PREFS_NAME = "royal_table_branding"
    private const val KEY_APP_NAME = "app_name"
    private const val KEY_LOGO_KEY = "logo_key"
    private const val KEY_LOGO_URL = "logo_url"

    fun save(context: Context, appName: String, logoKey: String, logoUrl: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APP_NAME, appName.ifBlank { "E's Place Savory Meals" })
            .putString(KEY_LOGO_KEY, logoKey.ifBlank { "emblem" })
            .putString(KEY_LOGO_URL, logoUrl)
            .apply()
    }

    fun load(context: Context): CachedBranding {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawName = prefs.getString(KEY_APP_NAME, "E's Place Savory Meals").orEmpty()
        val resolvedName = if (rawName.isBlank() || rawName == "Royal Table") {
            "E's Place Savory Meals"
        } else {
            rawName
        }
        return CachedBranding(
            appName = resolvedName,
            logoKey = prefs.getString(KEY_LOGO_KEY, "emblem").orEmpty().ifBlank { "emblem" },
            logoUrl = prefs.getString(KEY_LOGO_URL, "").orEmpty()
        )
    }
}

suspend fun encodeLogoUriToDataUrl(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }

        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (maxDim / sampleSize > 384) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val side = min(decoded.width, decoded.height)
        val xOffset = (decoded.width - side) / 2
        val yOffset = (decoded.height - side) / 2
        val square = Bitmap.createBitmap(decoded, xOffset, yOffset, side, side)
        val scaled = Bitmap.createScaledBitmap(square, 192, 192, true)
        if (square != decoded) square.recycle()
        if (scaled != decoded) decoded.recycle()

        var quality = 82
        var encoded: String
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val bytes = out.toByteArray()
            encoded = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
            quality -= 15
        } while (encoded.length > 60000 && quality >= 35)

        scaled.recycle()
        if (encoded.length <= 64000) encoded else null
    }.getOrNull()
}
