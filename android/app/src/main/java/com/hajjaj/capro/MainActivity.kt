// CAPro – كابرو
// الماسح الذكي للمستندات العربية
// Ahmed A A Hajjaj

package com.hajjaj.capro

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import com.hajjaj.capro.ui.AppRoot
import com.hajjaj.capro.ui.CaproTheme
import com.hajjaj.capro.ui.LockScreen

// FragmentActivity لأن نافذة البصمة تحتاجها
class MainActivity : FragmentActivity() {
    private lateinit var state: AppState
    private var locked by mutableStateOf(false)
    private var leftAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        state = AppState(this)
        locked = state.lock

        setContent {
            val app = remember { state }
            CompositionLocalProvider(
                LocalApp provides app,
                LocalLayoutDirection provides LayoutDirection.Rtl,
            ) {
                CaproTheme {
                    if (locked && app.lock) LockScreen { locked = false } else AppRoot()
                }
            }
        }
    }

    // الماسح والملفات تخرجنا مؤقتاً، فلا نقفل إلا بعد غياب فعلي
    override fun onStop() {
        super.onStop()
        leftAt = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        if (leftAt > 0 && state.lock && SystemClock.elapsedRealtime() - leftAt > GRACE_MS) locked = true
        leftAt = 0
    }

    private companion object {
        const val GRACE_MS = 45_000L
    }
}
