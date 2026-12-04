package app.islet.client
import app.islet.client.navigation.readRouteIntent
import app.islet.client.navigation.finishForMissingRoute
import app.islet.client.ui.ActivityPageOptions
import app.islet.client.ui.ActivityPageSlots
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.aritxonly.teak.common.search.teakSearchUnderlay
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.islet.client.feature.space.presentation.SpacePageViewModel
import app.islet.client.ui.TeakActivityScaffold

@androidx.compose.runtime.Composable
private fun spaceUnderlayChromeVisible(progress: () -> Float): Boolean {
    val visible by remember(progress) { androidx.compose.runtime.derivedStateOf { progress() < 0.999f } }
    return visible
}

class SpaceActivity : BLFunActivity() {
    private var lightStatusIcons = false

    internal fun syncSpaceStatusIcons(light: Boolean = lightStatusIcons) {
        lightStatusIcons = light
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = !light
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) syncSpaceStatusIcons()
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // MIUI may reset contrast on fold/rotation even when this Activity is retained.
        window.decorView.post { syncSpaceStatusIcons() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val mid = (readRouteIntent(intent) as? app.islet.client.core.navigation.Route.Space)?.mid
        if (mid == null || mid <= 0) {
            finishForMissingRoute("用户标识")
            return
        }
        val page = ViewModelProvider(this, viewModelFactory {
            initializer { SpacePageViewModel(AppGraph.spacePageResources(mid)) }
        })[SpacePageViewModel::class.java]
        setContent {
            val settings = AppGraph.settings
            val chrome = remember { SpaceChromeState() }
            val runtime = rememberSpaceScreenRuntime(mid, AppGraph.session.value, page.currentState())
            // 和设置页搜索同一套：底层内容上移 + 模糊 + 渐隐，搜索面板弹簧淡入。
            val animations = settings.animationsEnabled
            val searchProgress by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (chrome.tools.search) 1f else 0f,
                animationSpec = if (animations) {
                    com.aritxonly.teak.common.search.TeakSearchTransitionDefaults.spec()
                } else {
                    androidx.compose.animation.core.tween(0)
                },
                label = "space-search-underlay",
            )
            val searchAlpha by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (chrome.tools.search) 0f else 1f,
                animationSpec = androidx.compose.animation.core.tween(
                    if (animations) com.aritxonly.teak.common.search.TeakSearchTransitionDefaults.UnderlayAlphaMs else 0,
                ),
                label = "space-search-underlay-alpha",
            )
            com.aritxonly.teak.common.navigation.TeakMorphMenuProvider {
            val videoMorph = app.islet.client.ui.rememberVideoCardMorphMenuHandler(app.islet.client.ui.rememberVideoShareMorphItems())
            androidx.compose.runtime.CompositionLocalProvider(app.islet.client.ui.LocalVideoCardMorphMenu provides videoMorph) {
            app.islet.client.ui.PhotoViewerRoot(animationsEnabled = settings.animationsEnabled) {
            TeakActivityScaffold(
                settings = settings,
                onBack = { finish() },
                options = ActivityPageOptions(
                    showTopBar = false,
                    limitContentWidth = false,
                ),
                // 搜索层是整页覆盖，唱片不该浮在搜索页上。
                disc = app.islet.client.ui.ActivityDiscOptions(
                    showBackgroundDisc = !chrome.tools.search,
                ),
                slots = ActivityPageSlots(
                    overlay = {
                        if (spaceUnderlayChromeVisible { searchProgress }) {
                            androidx.compose.foundation.layout.Box(
                                androidx.compose.ui.Modifier
                                    .fillMaxSize()
                                    .teakSearchUnderlay({ searchProgress }, { searchAlpha }),
                            ) { SpaceTopChrome(chrome, onBack = { finish() }) }
                        }
                        SpaceSearchOverlay(runtime, chrome)
                        SpaceToolsDialogs(runtime, chrome, onBlocked = { finish() })
                    },
                    menuOverlay = { SpaceToolsMenu(runtime, chrome) },
                ),
            ) {
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier
                        .fillMaxSize()
                        .teakSearchUnderlay({ searchProgress }, { searchAlpha }),
                ) {
                    SpaceScreen(runtime = runtime,
                        onTitleChange = {}, chrome = chrome,
                        onBarBlurFractionChange = {}, onBannerDarkChange = { chrome.bannerIsDark = it })
                }
            }
            }
            }
            }
        }
    }
}
