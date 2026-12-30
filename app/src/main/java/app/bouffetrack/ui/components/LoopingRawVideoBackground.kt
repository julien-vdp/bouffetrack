package app.bouffetrack.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.annotation.RawRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Hardware-accelerated silent looping video background backed by TextureView + MediaPlayer.
 * Uses TextureView (not SurfaceView) so rounded corners, overlays and LazyColumn scrolling clip cleanly
 * without black punch-throughs. Starts hidden (alpha=0) over a static poster until the first frame renders.
 */
@Composable
fun LoopingRawVideoBackground(
    @RawRes rawResId: Int,
    modifier: Modifier = Modifier
) {
    key(rawResId) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        var firstFrameReady by remember(rawResId) { mutableStateOf(false) }
        val videoAlpha by animateFloatAsState(
            targetValue = if (firstFrameReady) 1f else 0f,
            animationSpec = tween(durationMillis = 280),
            label = "videoRevealAlpha"
        )

        val holder = remember(rawResId) { MediaPlayerHolder() }

        DisposableEffect(lifecycleOwner, rawResId) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> holder.resume()
                    Lifecycle.Event.ON_PAUSE -> holder.pause()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                holder.release()
            }
        }

        AndroidView(
            modifier = modifier.alpha(videoAlpha),
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            holder.start(
                                textureView = this@apply,
                                surfaceTexture = surfaceTexture,
                                viewWidth = width,
                                viewHeight = height,
                                rawResId = rawResId,
                                onFirstFrame = { firstFrameReady = true }
                            )
                        }

                        override fun onSurfaceTextureSizeChanged(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            holder.updateTransform(this@apply, width, height)
                        }

                        override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                            holder.release()
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                    }
                }
            }
        )
    }
}

private class MediaPlayerHolder {
    private var mediaPlayer: MediaPlayer? = null
    private var surface: Surface? = null
    private var videoWidth: Int = 0
    private var videoHeight: Int = 0
    private var isPrepared: Boolean = false

    fun start(
        textureView: TextureView,
        surfaceTexture: SurfaceTexture,
        viewWidth: Int,
        viewHeight: Int,
        @RawRes rawResId: Int,
        onFirstFrame: () -> Unit
    ) {
        release()
        val s = Surface(surfaceTexture)
        surface = s
        val mp = MediaPlayer()
        mediaPlayer = mp
        runCatching {
            val ctx = textureView.context
            runCatching {
                ctx.resources.openRawResourceFd(rawResId).use { afd ->
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
            }.onFailure {
                mp.setDataSource(ctx, Uri.parse("android.resource://${ctx.packageName}/$rawResId"))
            }
            mp.setSurface(s)
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.setOnVideoSizeChangedListener { _, w, h ->
                if (w > 0 && h > 0) {
                    videoWidth = w
                    videoHeight = h
                    updateTransform(textureView, textureView.width.takeIf { it > 0 } ?: viewWidth, textureView.height.takeIf { it > 0 } ?: viewHeight)
                }
            }
            mp.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    textureView.post { onFirstFrame() }
                }
                false
            }
            mp.setOnPreparedListener { player ->
                isPrepared = true
                if (player.videoWidth > 0 && player.videoHeight > 0) {
                    videoWidth = player.videoWidth
                    videoHeight = player.videoHeight
                    updateTransform(textureView, textureView.width.takeIf { it > 0 } ?: viewWidth, textureView.height.takeIf { it > 0 } ?: viewHeight)
                }
                runCatching { player.start() }
            }
            mp.setOnErrorListener { _, _, _ -> true }
            mp.prepareAsync()
        }.onFailure {
            release()
        }
    }

    /**
     * Center-crop biased toward Top-Right so Coach Karim (framed right-of-center) stays perfectly visible.
     */
    fun updateTransform(textureView: TextureView, viewWidth: Int, viewHeight: Int) {
        if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return
        val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
        val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()

        var scaleX = 1f
        var scaleY = 1f
        if (videoRatio > viewRatio) {
            // Video is wider than view -> scale horizontally and align right-biased
            scaleX = videoRatio / viewRatio
        } else {
            // Video is taller than view -> scale vertically and align top-biased
            scaleY = viewRatio / videoRatio
        }

        val matrix = Matrix()
        // Pivot toward right-top (0.78f, 0.18f) to keep Karim's face & torso centered cleanly on the right
        val pivotX = viewWidth * 0.78f
        val pivotY = viewHeight * 0.18f
        matrix.setScale(scaleX, scaleY, pivotX, pivotY)
        textureView.post {
            textureView.setTransform(matrix)
        }
    }

    fun pause() {
        runCatching {
            val mp = mediaPlayer ?: return
            if (isPrepared && mp.isPlaying) {
                mp.pause()
            }
        }
    }

    fun resume() {
        runCatching {
            val mp = mediaPlayer ?: return
            if (isPrepared && !mp.isPlaying) {
                mp.start()
            }
        }
    }

    fun release() {
        isPrepared = false
        runCatching { mediaPlayer?.setSurface(null) }
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        runCatching { surface?.release() }
        surface = null
    }
}
