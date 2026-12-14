package com.hajjaj.capro.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hajjaj.capro.LocalApp
import com.hajjaj.capro.core.Pdf
import kotlinx.coroutines.launch

// النص المستخرج، قابل للتعديل
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextScreen(docId: String) {
    val app = LocalApp.current
    val context = LocalContext.current
    val saved = app.library.doc(docId)?.text.orEmpty()
    var text by remember { mutableStateOf(saved) }
    val nothing = remember { saved.isBlank() }

    // نحفظ أي تعديل عند الخروج
    val latest by rememberUpdatedState(text)
    DisposableEffect(docId) {
        onDispose {
            if (latest != app.library.doc(docId)?.text.orEmpty()) {
                app.scope.launch { app.library.setText(docId, latest) }
            }
        }
    }

    Scaffold(
        containerColor = Brand.Ink,
        topBar = {
            TopAppBar(
                title = { Text("النص المستخرج") },
                navigationIcon = { IconButton({ app.back() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "رجوع") } },
                actions = {
                    IconButton({
                        val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clip.setPrimaryClip(ClipData.newPlainText("CAPro", text))
                        app.message = "تم النسخ"
                    }, enabled = text.isNotBlank()) { Icon(Icons.Outlined.ContentCopy, "نسخ") }
                    IconButton({ Pdf.shareText(context, text) }, enabled = text.isNotBlank()) {
                        Icon(Icons.Outlined.IosShare, "مشاركة")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand.Ink),
            )
        },
    ) { pad ->
        Box(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (nothing) {
                Text(
                    "لم يتم العثور على نص واضح جرب فلتر أبيض وأسود مع إضاءة أفضل",
                    color = Brand.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(32.dp).align(Alignment.Center),
                )
            } else {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    textStyle = TextStyle(fontSize = 16.sp, lineHeight = 27.sp),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Brand.Surface,
                        focusedContainerColor = Brand.Surface,
                        unfocusedBorderColor = Brand.Line,
                    ),
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxSize()
                        .padding(16.dp),
                )
            }
        }
    }
}
