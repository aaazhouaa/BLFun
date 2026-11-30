package com.blfun.feature.live.presentation

import android.content.Context
import android.view.View
import com.blfun.core.domain.LivePlayback

internal interface LiveVideoOutput {
    fun createView(context: Context): View
    fun bindView(view: View)
    fun releaseView(view: View)
}
internal interface LivePlaybackRuntime : LivePlayback, LiveVideoOutput
