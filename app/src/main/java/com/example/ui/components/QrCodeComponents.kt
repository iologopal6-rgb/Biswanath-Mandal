package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.qr.QrCodeEncoder
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.ChakraPetchFontFamily
import java.io.File

fun buildUpiPaymentUri(
    upiId: String,
    merchantLabel: String,
    amount: Int? = null
): String {
    val cleanUpi = upiId.trim().ifBlank { "ffarena.pay@upi" }
    val cleanLabel = merchantLabel.trim().ifBlank { "FF Arena" }
    val base = "upi://pay?pa=${Uri.encode(cleanUpi)}&pn=${Uri.encode(cleanLabel)}&cu=INR"
    return if (amount != null && amount > 0) "$base&am=$amount" else base
}

fun copyPickedQrImageToInternalStorage(context: Context, uri: Uri): String? {
    return runCatching {
        val target = File(context.filesDir, "admin_payment_qr.png")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null
        target.absolutePath
    }.getOrNull()
}

private fun loadPaymentQrImageBitmap(
    upiId: String,
    qrLabel: String,
    customQrImagePath: String
): Pair<ImageBitmap, Boolean> {
    if (customQrImagePath.isNotBlank()) {
        val file = File(customQrImagePath)
        if (file.exists()) {
            val decoded = BitmapFactory.decodeFile(file.absolutePath)
            if (decoded != null) {
                return decoded.asImageBitmap() to true
            }
        }
    }
    val payload = buildUpiPaymentUri(upiId = upiId, merchantLabel = qrLabel)
    val matrix = QrCodeEncoder.encode(payload)
    val quietZone = 3
    val totalModules = matrix.size + quietZone * 2
    val scale = 8
    val pixelSize = totalModules * scale
    val bitmap = Bitmap.createBitmap(pixelSize, pixelSize, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(pixelSize * pixelSize) { AndroidColor.WHITE }

    for (r in 0 until matrix.size) {
        for (c in 0 until matrix.size) {
            if (matrix[r, c]) {
                val startY = (r + quietZone) * scale
                val startX = (c + quietZone) * scale
                for (dy in 0 until scale) {
                    val rowOffset = (startY + dy) * pixelSize + startX
                    for (dx in 0 until scale) {
                        pixels[rowOffset + dx] = AndroidColor.BLACK
                    }
                }
            }
        }
    }
    bitmap.setPixels(pixels, 0, pixelSize, 0, 0, pixelSize, pixelSize)
    return bitmap.asImageBitmap() to false
}

@Composable
fun PaymentQrCard(
    upiId: String,
    qrLabel: String,
    customQrImagePath: String,
    qrSize: Dp = 176.dp,
    onZoomClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val (qrBitmap, isCustomImage) = remember(upiId, qrLabel, customQrImagePath) {
        loadPaymentQrImageBitmap(
            upiId = upiId,
            qrLabel = qrLabel,
            customQrImagePath = customQrImagePath
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ArenaObsidian.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCode2,
                    contentDescription = null,
                    tint = ArenaEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = qrLabel.ifBlank { stringResource(R.string.qr_default_label) },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .then(
                        if (onZoomClick != null) {
                            Modifier.clickable(onClick = onZoomClick)
                        } else {
                            Modifier
                        }
                    )
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = qrBitmap,
                    contentDescription = stringResource(R.string.cd_payment_qr),
                    contentScale = if (isCustomImage) ContentScale.Fit else ContentScale.FillBounds,
                    filterQuality = if (isCustomImage) FilterQuality.Medium else FilterQuality.None,
                    modifier = Modifier
                        .size(qrSize)
                        .testTag("payment_qr_image")
                )
            }

            Text(
                text = if (isCustomImage) {
                    stringResource(R.string.qr_custom_badge)
                } else {
                    stringResource(R.string.qr_scan_upi_hint)
                },
                style = MaterialTheme.typography.bodySmall,
                color = ArenaTextSecondary,
                textAlign = TextAlign.Center
            )

            if (onZoomClick != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onZoomClick)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ZoomIn,
                        contentDescription = null,
                        tint = ArenaEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.qr_zoom_button),
                        style = MaterialTheme.typography.labelMedium,
                        color = ArenaEmerald
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentQrZoomDialog(
    upiId: String,
    qrLabel: String,
    customQrImagePath: String,
    onDismiss: () -> Unit
) {
    val (qrBitmap, isCustomImage) = remember(upiId, qrLabel, customQrImagePath) {
        loadPaymentQrImageBitmap(
            upiId = upiId,
            qrLabel = qrLabel,
            customQrImagePath = customQrImagePath
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaCard,
        titleContentColor = ArenaTextPrimary,
        textContentColor = ArenaTextSecondary,
        title = {
            Text(
                text = qrLabel.ifBlank { stringResource(R.string.qr_default_label) },
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .padding(14.dp)
                ) {
                    Image(
                        bitmap = qrBitmap,
                        contentDescription = stringResource(R.string.cd_payment_qr),
                        contentScale = if (isCustomImage) ContentScale.Fit else ContentScale.FillBounds,
                        filterQuality = if (isCustomImage) FilterQuality.Medium else FilterQuality.None,
                        modifier = Modifier.size(240.dp)
                    )
                }
                Text(
                    text = if (isCustomImage) {
                        stringResource(R.string.qr_custom_badge)
                    } else {
                        stringResource(R.string.qr_scan_upi_hint)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaTextMuted,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close_label), color = ArenaEmerald)
            }
        }
    )
}
