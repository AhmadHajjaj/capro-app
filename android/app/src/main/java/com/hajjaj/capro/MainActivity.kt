// CAPro – كابرو
// الماسح الذكي للمستندات العربية
// Ahmed A A Hajjaj

package com.hajjaj.capro

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import com.hajjaj.capro.core.Sounds
import android.graphics.Color as AColor
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import com.hajjaj.capro.ui.AppRoot
import com.hajjaj.capro.ui.Brand
import com.hajjaj.capro.ui.WelcomeScreen
import com.hajjaj.capro.ui.CaproTheme
import com.hajjaj.capro.ui.LockScreen
import com.hajjaj.capro.ui.SplashScreen

// FragmentActivity لأن نافذة البصمة تحتاجها
class MainActivity : FragmentActivity() {
    private lateinit var state: AppState
    private var locked by mutableStateOf(false)
    private var leftAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // منع تصوير الشاشة وتسجيلها، وإخفاء المحتوى في قائمة التطبيقات الأخيرة
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)

        state = AppState(this)
        Sounds.init(this)
        Sounds.enabled = state.sounds
        locked = state.lock
        // شاشة البداية مرة وحدة عند الفتح
        val fresh = savedInstanceState == null

        setContent {
            val app = remember { state }
            CompositionLocalProvider(
                LocalApp provides app,
                LocalLayoutDirection provides LayoutDirection.Rtl,
            ) {
                // المظهر حسب الاختيار أو حسب الجهاز
                val systemDark = isSystemInDarkTheme()
                val dark = when (app.theme) {
                    ThemeMode.System -> systemDark
                    ThemeMode.Light -> false
                    ThemeMode.Dark -> true
                }
                Brand.dark = dark
                SideEffect {
                    val bars = if (dark) SystemBarStyle.dark(AColor.TRANSPARENT) else SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
                    enableEdgeToEdge(bars, bars)
                }
                CaproTheme {
                    var splash by rememberSaveable { mutableStateOf(fresh) }

                    // انتقال ناعم: الشعار يكبر ويختفي، والرئيسية تطلع
                    AnimatedContent(
                        targetState = splash,
                        transitionSpec = {
                            (fadeIn(tween(700, delayMillis = 150)) + scaleIn(tween(700, delayMillis = 150, easing = FastOutSlowInEasing), initialScale = 0.96f))
                                .togetherWith(fadeOut(tween(450)) + scaleOut(tween(450, easing = FastOutSlowInEasing), targetScale = 1.08f))
                        },
                        label = "splash",
                    ) { showing ->
                        when {
                            showing -> SplashScreen { splash = false }
                            !app.welcomed -> WelcomeScreen { app.finishWelcome() }
                            locked && app.lock -> LockScreen { locked = false }
                            else -> AppRoot()
                        }
                    }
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
