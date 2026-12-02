package com.example.data

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

sealed interface QrScanOutcome {
    data class TableSession(val branchId: String, val tableNumber: String, val raw: String) : QrScanOutcome
    data class MenuShortcut(val branchId: String, val raw: String) : QrScanOutcome
    data class PromoCode(val code: String, val raw: String) : QrScanOutcome
    data class OrderTracking(val orderRef: String, val raw: String) : QrScanOutcome
    data class Invalid(val reason: String) : QrScanOutcome
}

object QrCodeUtils {

    fun generateQrBitmap(payload: String, sizePx: Int = 512): Bitmap? {
        if (payload.isBlank()) return null
        return try {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            val darkPurple = Color.rgb(64, 20, 111) // Deep Purple #40146F
            val white = Color.WHITE
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) darkPurple else white
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun parseQrPayload(raw: String): QrScanOutcome {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) {
            return QrScanOutcome.Invalid("QR code is empty. Scan an E's Place Savory Meals QR code or enter a code manually.")
        }
        val parts = trimmed.split(":")
        return when {
            parts.size >= 3 && parts[0].equals("ROYALTABLE", ignoreCase = true) -> {
                val branchId = parts[1].trim()
                val tableNo = parts[2].trim()
                if (branchId.isBlank() || tableNo.isBlank()) {
                    QrScanOutcome.Invalid("Malformed table QR code ($trimmed).")
                } else {
                    QrScanOutcome.TableSession(branchId, tableNo, trimmed)
                }
            }
            parts.size >= 2 && parts[0].equals("RTMENU", ignoreCase = true) -> {
                QrScanOutcome.MenuShortcut(parts[1].trim(), trimmed)
            }
            parts.size >= 2 && parts[0].equals("RTPROMO", ignoreCase = true) -> {
                QrScanOutcome.PromoCode(parts[1].trim().uppercase(), trimmed)
            }
            parts.size >= 2 && parts[0].equals("RTTRACK", ignoreCase = true) -> {
                QrScanOutcome.OrderTracking(parts[1].trim().uppercase(), trimmed)
            }
            trimmed.matches(Regex("^T\\d{1,3}$", RegexOption.IGNORE_CASE)) -> {
                QrScanOutcome.TableSession("branch_vi", trimmed.uppercase(), "ROYALTABLE:branch_vi:${trimmed.uppercase()}")
            }
            trimmed.startsWith("RT-", ignoreCase = true) -> {
                QrScanOutcome.OrderTracking(trimmed.uppercase(), trimmed)
            }
            else -> QrScanOutcome.Invalid("Unrecognized QR code \"$trimmed\". Expected an E's Place Savory Meals table, menu, promo, or order code.")
        }
    }
}
