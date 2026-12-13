package com.brayan.launcher

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.flow.MutableStateFlow

data class TrackInfo(
    val title: String,
    val artist: String,
    val durationMs: Long,
    val art: Bitmap?,
    val pkg: String
)

/** Lee lo que suena en Spotify, SoundCloud o cualquier app de música, y la controla. */
object Media {
    val track = MutableStateFlow<TrackInfo?>(null)
    val playing = MutableStateFlow(false)
    val notifArt = HashMap<String, Bitmap>()

    private var controller: MediaController? = null
    private var sessionListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private var basePos = 0L
    private var baseTime = 0L
    private var speed = 1f

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = refresh()
        override fun onPlaybackStateChanged(state: PlaybackState?) = refresh()
        override fun onSessionDestroyed() = refresh()
    }

    fun hasAccess(ctx: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

    fun attach(ctx: Context) {
        val mgr = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        val comp = ComponentName(ctx, MediaListener::class.java)
        try {
            if (sessionListener == null) {
                val l = MediaSessionManager.OnActiveSessionsChangedListener { list -> pick(list) }
                sessionListener = l
                mgr.addOnActiveSessionsChangedListener(l, comp)
            }
            pick(mgr.getActiveSessions(comp))
        } catch (e: SecurityException) {
            // Falta el permiso de notificaciones; se ignora hasta que se active.
        }
    }

    private fun pick(list: List<MediaController>?) {
        val best = list?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list?.firstOrNull()
        if (best?.sessionToken != controller?.sessionToken) {
            controller?.unregisterCallback(callback)
            controller = best
            controller?.registerCallback(callback)
        }
        refresh()
    }

    fun refresh() {
        val c = controller
        val md = c?.metadata
        if (c == null || md == null) {
            track.value = null
            playing.value = false
            return
        }
        val st = c.playbackState
        val title = md.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: ""
        val artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: ""
        val art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: notifArt[c.packageName]
        basePos = st?.position ?: 0L
        baseTime = st?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime()
        speed = st?.playbackSpeed ?: 1f
        playing.value = st?.state == PlaybackState.STATE_PLAYING
        track.value = TrackInfo(title, artist, md.getLong(MediaMetadata.METADATA_KEY_DURATION), art, c.packageName)
    }

    fun positionMs(): Long {
        val t = track.value ?: return 0L
        var p = basePos
        if (playing.value) p += ((SystemClock.elapsedRealtime() - baseTime) * speed).toLong()
        if (t.durationMs > 0) p = p.coerceAtMost(t.durationMs)
        return p.coerceAtLeast(0L)
    }

    fun togglePlay() {
        val c = controller?.transportControls ?: return
        if (playing.value) c.pause() else c.play()
    }

    fun next() { controller?.transportControls?.skipToNext() }
    fun prev() { controller?.transportControls?.skipToPrevious() }
}

class MediaListener : NotificationListenerService() {
    override fun onListenerConnected() {
        Media.attach(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val n = sbn.notification ?: return
        if (n.extras.containsKey("android.mediaSession") || n.category == Notification.CATEGORY_TRANSPORT) {
            try {
                val d = n.getLargeIcon()?.loadDrawable(this)
                val bmp = if (d is BitmapDrawable) d.bitmap else d?.toBitmap()
                if (bmp != null) {
                    Media.notifArt[sbn.packageName] = bmp
                    Media.refresh()
                }
            } catch (e: Exception) {
                // sin carátula
            }
        }
    }
}
