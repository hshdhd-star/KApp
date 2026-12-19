package com.example.ui.components

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.PhotoEntity
import com.example.data.isVideoMedia

/**
 * Tracks up to [maxConcurrent] visible video item IDs inside a LazyVerticalGrid so
 * muted inline video previews stay smooth and never exhaust hardware codec slots.
 */
@Composable
fun rememberActiveVideoPreviewIds(
  gridState: LazyGridState,
  items: List<PhotoEntity>,
  maxConcurrent: Int = 4,
): State<Set<Long>> {
  val videoIds = remember(items) { items.filter { it.isVideoMedia() }.map { it.id }.toSet() }
  return remember(gridState, videoIds, maxConcurrent) {
    derivedStateOf {
      if (videoIds.isEmpty()) emptySet()
      else {
        gridState.layoutInfo.visibleItemsInfo
          .asSequence()
          .mapNotNull { info -> info.key as? Long }
          .filter { it in videoIds }
          .take(maxConcurrent)
          .toSet()
      }
    }
  }
}

/**
 * Muted, looping inline video preview backed by TextureView + MediaPlayer.
 * Respects rounded card clipping cleanly, shows the static thumbnail until the
 * first frame renders, and falls back silently if the URI cannot decode.
 */
@Composable
fun MutedVideoPreview(
  photo: PhotoEntity,
  playPreview: Boolean,
  contentDescription: String,
  contentScale: ContentScale = ContentScale.Crop,
  modifier: Modifier = Modifier,
) {
  val parsedUri = remember(photo.uriString) {
    photo.uriString?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
  }
  val canPlay = playPreview && parsedUri != null
  var firstFrameReady by remember(photo.id, canPlay) { mutableStateOf(false) }
  var hasError by remember(photo.id, canPlay) { mutableStateOf(false) }

  Box(modifier = modifier) {
    PhotoThumbnail(
      photo = photo,
      contentDescription = contentDescription,
      contentScale = contentScale,
      modifier = Modifier.fillMaxSize(),
    )

    if (canPlay && !hasError) {
      var playerHolder by remember(photo.id) { mutableStateOf<MediaPlayer?>(null) }
      var surfaceHolder by remember(photo.id) { mutableStateOf<Surface?>(null) }

      DisposableEffect(photo.id, parsedUri) {
        onDispose {
          runCatching {
            playerHolder?.stop()
            playerHolder?.release()
          }
          runCatching { surfaceHolder?.release() }
          playerHolder = null
          surfaceHolder = null
        }
      }

      AndroidView(
        factory = { ctx ->
          TextureView(ctx).apply {
            alpha = 0f
            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
              override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                if (hasError) return
                val surface = Surface(st)
                surfaceHolder = surface
                runCatching {
                  val mp = MediaPlayer()
                  playerHolder = mp
                  mp.setDataSource(ctx, parsedUri)
                  mp.setSurface(surface)
                  mp.isLooping = true
                  mp.setVolume(0f, 0f)
                  mp.setOnPreparedListener { readyMp ->
                    runCatching {
                      readyMp.start()
                      firstFrameReady = true
                      alpha = 1f
                    }.onFailure {
                      hasError = true
                    }
                  }
                  mp.setOnErrorListener { _, _, _ ->
                    hasError = true
                    alpha = 0f
                    true
                  }
                  mp.prepareAsync()
                }.onFailure {
                  runCatching { surface.release() }
                  surfaceHolder = null
                  hasError = true
                }
              }

              override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) = Unit

              override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                runCatching {
                  playerHolder?.stop()
                  playerHolder?.release()
                }
                runCatching { surfaceHolder?.release() }
                playerHolder = null
                surfaceHolder = null
                return true
              }

              override fun onSurfaceTextureUpdated(st: SurfaceTexture) {
                if (!firstFrameReady && !hasError) {
                  firstFrameReady = true
                  alpha = 1f
                }
              }
            }
          }
        },
        update = { view ->
          if (firstFrameReady && !hasError) {
            view.alpha = 1f
          }
        },
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}
