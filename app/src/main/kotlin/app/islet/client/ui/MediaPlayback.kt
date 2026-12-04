package app.islet.client.ui
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.islet.client.infra.playback.MediaPlaybackSession

class MediaActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        app.islet.client.AppGraph.ensure(context.applicationContext)
        val session = app.islet.client.AppGraph.mediaControls.current ?: return
        when (intent?.action) {
            MediaPlaybackSession.ACTION_TOGGLE -> session.toggle()
            MediaPlaybackSession.ACTION_REWIND -> session.seekBy(-10_000)
            MediaPlaybackSession.ACTION_FORWARD -> session.seekBy(10_000)
            MediaPlaybackSession.ACTION_PREV -> session.previous()
            MediaPlaybackSession.ACTION_NEXT -> session.next()
        }
    }
}
