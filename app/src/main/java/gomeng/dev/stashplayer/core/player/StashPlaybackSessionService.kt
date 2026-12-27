package gomeng.dev.stashplayer.core.player

import android.content.Intent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import gomeng.dev.stashplayer.app.StashPlayerApp

class StashPlaybackSessionService : MediaSessionService() {
    private val sessions get() = (application as StashPlayerApp).playbackSessions
    private var registered: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        sessions.bind(this)
    }

    internal fun replaceSession(session: MediaSession?) {
        if (registered === session) return
        registered?.let(::removeSession)
        registered = session
        session?.let(::addSession)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = registered

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (registered?.player?.playWhenReady != true) {
            sessions.close()
            stopSelf()
        }
    }

    override fun onDestroy() {
        sessions.unbind(this)
        replaceSession(null)
        super.onDestroy()
    }
}
