package com.hajjaj.capro.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MergeType
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.hajjaj.capro.LocalApp
import com.hajjaj.capro.Screen
import com.hajjaj.capro.Section
import com.hajjaj.capro.data.ScanMode
import kotlinx.coroutines.launch

val Section.icon: ImageVector
    get() = when (this) {
        Section.Docs -> Icons.Outlined.Folder
        Section.Templates -> Icons.Outlined.Dashboard
        Section.Merge -> Icons.Outlined.MergeType
        Section.Settings -> Icons.Outlined.Settings
    }

// الجوال: شريط سفلي، والتابلت: شريط جانبي
@Composable
fun isWide(): Boolean = LocalConfiguration.current.screenWidthDp >= 600

@Composable
fun AppRoot() {
    val app = LocalApp.current
    val snackbar = remember { SnackbarHostState() }
    val wide = isWide()

    val scan = rememberScanner { uris -> app.scope.launch { app.finish(uris, PendingMode.mode) } }
    val import = rememberImporter { uris -> app.scope.launch { app.finish(uris, ScanMode.Document) } }
    val actions = remember(scan, import) {
        ScanActions(
            scan = { mode -> PendingMode.mode = mode; scan(mode) },
            import = import,
        )
    }

    LaunchedEffect(app.message) {
        app.message?.let {
            snackbar.showSnackbar(it)
            app.message = null
        }
    }

    BackHandler(enabled = app.stack.isNotEmpty()) { app.back() }

    Box(Modifier.fillMaxSize()) {
        val top = app.stack.lastOrNull()
        if (top != null) {
            when (top) {
                is Screen.Editor -> EditorScreen(top.docId)
                is Screen.Text -> TextScreen(top.docId)
                is Screen.Fill -> TemplateFillScreen(top.templateId)
            }
        } else {
            Sections(wide, actions)
        }

        app.busy?.let { BusyOverlay(it) }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }
}

class ScanActions(val scan: (ScanMode) -> Unit, val import: () -> Unit)

// آخر وضع مسح مختار، حتى نعرفه لما يرجع الماسح
private object PendingMode {
    var mode: ScanMode = ScanMode.Document
}

@Composable
private fun Sections(wide: Boolean, actions: ScanActions) {
    val app = LocalApp.current

    val body: @Composable () -> Unit = {
        when (app.section) {
            Section.Docs -> HomeScreen(actions)
            Section.Templates -> TemplatesScreen()
            Section.Merge -> MergeScreen()
            Section.Settings -> SettingsScreen()
        }
    }

    if (wide) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail(
                containerColor = Brand.Surface,
                header = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(12.dp))
                        CaproMark(44.dp)
                        Spacer(Modifier.height(20.dp))
                        FloatingActionButton(onClick = { actions.scan(ScanMode.Document) }, containerColor = Brand.Gold, contentColor = Brand.Ink) {
                            Icon(Icons.Filled.DocumentScanner, "مسح جديد")
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                },
            ) {
                Section.entries.forEach { s ->
                    NavigationRailItem(
                        selected = app.section == s,
                        onClick = { app.section = s },
                        icon = { Icon(s.icon, null) },
                        label = { Text(s.title) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = Brand.Gold,
                            selectedTextColor = Brand.Gold,
                            indicatorColor = Brand.Gold.copy(alpha = 0.16f),
                        ),
                    )
                }
            }
            VerticalDivider(color = Brand.Line)
            Box(Modifier.fillMaxHeight().weight(1f)) { body() }
        }
    } else {
        Scaffold(
            containerColor = Brand.Ink,
            bottomBar = {
                NavigationBar(containerColor = Brand.Surface) {
                    Section.entries.forEach { s ->
                        NavigationBarItem(
                            selected = app.section == s,
                            onClick = { app.section = s },
                            icon = { Icon(s.icon, null) },
                            label = { Text(s.title) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Brand.Gold,
                                selectedTextColor = Brand.Gold,
                                indicatorColor = Brand.Gold.copy(alpha = 0.16f),
                            ),
                        )
                    }
                }
            },
        ) { pad ->
            Box(Modifier.padding(pad)) { body() }
        }
    }
}
