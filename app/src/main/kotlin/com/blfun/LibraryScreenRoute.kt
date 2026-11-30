package com.blfun

import com.blfun.navigateToVideo
import com.blfun.navigateToLogin
import android.content.Context
import androidx.compose.runtime.Composable
import com.blfun.ui.LibraryScreen
import com.blfun.ui.LibraryScreenRequest
import com.blfun.ui.LibraryNavigation

@Composable
internal fun LibraryScreenRoute(
    context: Context, fixedMode: Int = 0, title: String = "收藏",
    searchOverlayHost: com.blfun.ui.LibrarySearchOverlayHost? = null,
) {
    val owner = AppGraph.session.value?.mid
    LibraryScreen(
        LibraryScreenRequest(owner != null, owner, fixedMode, title, AppGraph.session.identity.revision),
        LibraryNavigation({ navigateToLogin(context) }, { (context as? android.app.Activity)?.finish() },
            { navigateToVideo(context, it) }),
        AppGraph.libraryDependencies,
        searchOverlayHost = searchOverlayHost,
    )
}
