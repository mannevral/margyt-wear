package cat.narezany.margytplus.ui

import android.content.Context
import androidx.media3.ui.PlayerView
import cat.narezany.margytplus.data.FeedVideo

class FeedPlayback(context: Context, userAgent: String) {
    fun bind(view: PlayerView, id: String) {}
    fun select(video: FeedVideo) {}
    fun setForeground(foreground: Boolean) {}
    fun setMuted(muted: Boolean) {}
    fun setAutoAdvance(enabled: Boolean) {}
    fun setSpeed(speed: Float) {}
    fun togglePlayback() {}
    fun dispose() {}
    fun isPlaying(): Boolean = false
    fun getBuffering(): Boolean = false
    fun getFailed(): Boolean = false
    fun getFrameReady(): Boolean = false
    fun getPosition(): Long = 0
    fun getDuration(): Long = 0
}
