package com.example.mpip_locationteam.ui.profile

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

const val INVITE_QR_PREFIX = "blizu://invite/"
const val VIBER_PACKAGE_NAME = "com.viber.voip"

private val INVITE_CODE_REGEX = Regex("^[A-Z0-9]{6}$")

fun buildInviteQrPayload(code: String): String {
    return "$INVITE_QR_PREFIX${code.trim().uppercase()}"
}

fun parseInviteCodeFromQr(rawValue: String?): String? {
    if (rawValue.isNullOrBlank()) return null
    val trimmed = rawValue.trim()
    val candidate = when {
        trimmed.startsWith(INVITE_QR_PREFIX, ignoreCase = true) ->
            trimmed.substring(INVITE_QR_PREFIX.length).trim()
        else -> trimmed
    }.uppercase()
    return candidate.takeIf { INVITE_CODE_REGEX.matches(it) }
}

fun buildInviteShareText(elderlyName: String, code: String): String {
    val normalizedCode = code.trim().uppercase()
    val name = elderlyName.trim().ifBlank { "me" }
    return "Join Blizu to help look after $name. Use invite code: $normalizedCode"
}

fun generateInviteQrBitmap(code: String, sizePx: Int = 512): Bitmap? = runCatching {
    val payload = buildInviteQrPayload(code)
    val hints = mapOf(
        EncodeHintType.MARGIN to 1,
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
    )
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val pixels = IntArray(sizePx * sizePx)
    for (y in 0 until sizePx) {
        val offset = y * sizePx
        for (x in 0 until sizePx) {
            pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
        }
    }
    Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
    }
}.getOrNull()

fun shareInviteCode(context: Context, elderlyName: String, code: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, buildInviteShareText(elderlyName, code))
    }
    val chooser = Intent.createChooser(sendIntent, "Share invite code")
    context.startActivity(chooser)
}

/**
 * Attempts to open Viber directly with the invite message.
 * Falls back to the system share chooser if Viber is not installed and returns false.
 */
fun shareInviteViaViber(context: Context, elderlyName: String, code: String): Boolean {
    val message = buildInviteShareText(elderlyName, code)
    val viberIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage(VIBER_PACKAGE_NAME)
        putExtra(Intent.EXTRA_TEXT, message)
    }
    return try {
        context.startActivity(viberIntent)
        true
    } catch (_: ActivityNotFoundException) {
        shareInviteCode(context, elderlyName, code)
        false
    }
}

fun isViberInstalled(context: Context): Boolean {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage(VIBER_PACKAGE_NAME)
    }
    return intent.resolveActivity(context.packageManager) != null
}

fun startInviteQrScan(
    context: Context,
    onCodeScanned: (String) -> Unit,
    onCancelled: () -> Unit = {},
    onError: (String) -> Unit,
) {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .enableAutoZoom()
        .build()

    val scanner = GmsBarcodeScanning.getClient(context, options)
    scanner.startScan()
        .addOnSuccessListener { barcode ->
            val rawValue = barcode.rawValue
            if (!rawValue.isNullOrBlank()) {
                onCodeScanned(rawValue)
            } else {
                onError("Could not read QR code. Please enter the code manually.")
            }
        }
        .addOnCanceledListener {
            onCancelled()
        }
        .addOnFailureListener { error ->
            onError(
                error.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "QR scanner is unavailable. Please enter the code manually."
            )
        }
}
