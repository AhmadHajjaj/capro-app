package com.hajjaj.capro.ui

import android.app.Activity
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.hajjaj.capro.LocalApp
import com.hajjaj.capro.core.Imaging
import com.hajjaj.capro.data.ScanMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// ماسح Google: قص الحواف تلقائي
@Composable
fun rememberScanner(onResult: (List<Uri>) -> Unit): (ScanMode) -> Unit {
    val activity = LocalActivity.current
    val app = LocalApp.current
    val latest by rememberUpdatedState(onResult)

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            val result = GmsDocumentScanningResult.fromActivityResultIntent(r.data)
            latest(result?.pages?.map { it.imageUri }.orEmpty())
        }
    }

    return remember(activity, launcher) {
        { mode: ScanMode ->
            val options = GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(true)
                .setPageLimit(mode.maxPages)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .build()
            if (activity != null) {
                GmsDocumentScanning.getClient(options).getStartScanIntent(activity)
                    .addOnSuccessListener { launcher.launch(IntentSenderRequest.Builder(it).build()) }
                    .addOnFailureListener { app.message = "ما قدرنا نفتح الماسح على هذا الجهاز" }
            }
        }
    }
}

// استيراد صور أو PDF
@Composable
fun rememberImporter(onResult: (List<Uri>) -> Unit): () -> Unit {
    val latest by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { latest(it) }
    return remember(launcher) { { launcher.launch(arrayOf("application/pdf", "image/*")) } }
}

// صورة مصغّرة تتحمّل بالخلفية
@Composable
fun Thumb(file: File?, modifier: Modifier = Modifier, maxSide: Int = 480, fit: Boolean = false) {
    val bitmap by produceState<Bitmap?>(null, file, maxSide) {
        value = file?.let { f -> withContext(Dispatchers.IO) { runCatching { Imaging.decode(f, maxSide) }.getOrNull() } }
    }

    Box(modifier.background(if (fit) Color.Transparent else Brand.Raised), contentAlignment = Alignment.Center) {
        val b = bitmap
        if (b != null) {
            Image(
                b.asImageBitmap(),
                contentDescription = null,
                contentScale = if (fit) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (!fit) {
            Icon(Icons.Outlined.Description, null, tint = Brand.Muted)
        }
    }
}

// نافذة الانتظار
@Composable
fun BusyOverlay(label: String) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .background(Brand.Surface, RoundedCornerShape(20.dp))
                .border(1.dp, Brand.Line, RoundedCornerShape(20.dp))
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(Modifier.size(22.dp), color = Brand.Gold, strokeWidth = 2.5.dp)
            Text(label, fontWeight = FontWeight.SemiBold)
        }
    }
}

// شريحة اختيار
@Composable
fun Chip(title: String, selected: Boolean = false, icon: ImageVector? = null, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(title, fontWeight = FontWeight.SemiBold) },
        leadingIcon = if (icon == null) null else {
            { Icon(icon, null, Modifier.size(18.dp), tint = if (selected) Brand.Ink else Brand.Gold) }
        },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Brand.Surface,
            labelColor = Brand.Text,
            selectedContainerColor = Brand.Gold,
            selectedLabelColor = Brand.Ink,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Brand.Line,
            selectedBorderColor = Color.Transparent,
        ),
    )
}

fun Modifier.card(radius: Int = 20): Modifier = this
    .background(Brand.Surface, RoundedCornerShape(radius.dp))
    .border(1.dp, Brand.Line, RoundedCornerShape(radius.dp))
