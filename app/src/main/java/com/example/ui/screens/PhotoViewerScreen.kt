package com.example.ui.screens

import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.PhotoEntity
import com.example.data.isVideoMedia
import com.example.ui.components.PhotoThumbnail
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoViewerScreen(
  photos: List<PhotoEntity>,
  initialIndex: Int,
  albumId: Long?,
  kpopMemberId: Long? = null,
  isHiddenContext: Boolean = false,
  onBack: () -> Unit,
  onToggleFavorite: (Long) -> Unit,
  @Suppress("UNUSED_PARAMETER") onAddToAlbum: (Long) -> Unit,
  onMoveToAlbum: (Long) -> Unit,
  onToggleHidden: (Long, Boolean) -> Unit,
  onSetAsCover: (albumId: Long, photoId: Long) -> Unit,
  onSetAsMemberAvatar: ((memberId: Long, photoId: Long) -> Unit)? = null,
  onUpdateDetails: (photoId: Long, title: String, note: String) -> Unit,
  onDeletePhoto: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  if (photos.isEmpty()) {
    onBack()
    return
  }

  val pagerState = rememberPagerState(
    initialPage = initialIndex.coerceIn(0, photos.lastIndex),
    pageCount = { photos.size },
  )
  var chromeVisible by remember { mutableStateOf(true) }
  var showInfoSheet by remember { mutableStateOf(false) }
  var isMuted by remember { mutableStateOf(false) }

  val currentPhoto = photos.getOrNull(pagerState.currentPage) ?: return
  val dateFormatter = remember { SimpleDateFormat("EEEE, MMM d, yyyy · h:mm a", Locale.getDefault()) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF07090D))
  ) {
    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxSize(),
    ) { page ->
      val photo = photos[page]
      val isVideo = remember(photo) { photo.isVideoMedia() }
      val isActivePage = pagerState.currentPage == page

      if (isVideo) {
        VideoPlayerPage(
          photo = photo,
          isActivePage = isActivePage,
          chromeVisible = chromeVisible,
          isMuted = isMuted,
          onToggleChrome = { chromeVisible = !chromeVisible },
          onToggleMute = { isMuted = !isMuted },
        )
      } else {
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }

        Box(
          modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
              detectTapGestures(
                onTap = { chromeVisible = !chromeVisible },
                onDoubleTap = {
                  if (scale > 1.2f) {
                    scale = 1f
                    offset = Offset.Zero
                  } else {
                    scale = 2.4f
                  }
                },
              )
            }
            .pointerInput(scale) {
              detectTransformGestures { _, pan, zoom, _ ->
                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                scale = nextScale
                offset = if (nextScale > 1f) offset + pan else Offset.Zero
              }
            },
          contentAlignment = Alignment.Center,
        ) {
          PhotoThumbnail(
            photo = photo,
            contentDescription = photo.title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxSize()
              .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
              },
          )
        }
      }
    }

    // Top Chrome
    AnimatedVisibility(
      visible = chromeVisible,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.TopCenter),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent))
          )
          .statusBarsPadding()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = currentPhoto.title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${pagerState.currentPage + 1} of ${photos.size}",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.75f),
          )
        }
        IconButton(onClick = { showInfoSheet = true }) {
          Icon(Icons.Rounded.Info, contentDescription = "Photo details", tint = Color.White)
        }
      }
    }

    // Bottom Chrome Action Bar
    AnimatedVisibility(
      visible = chromeVisible,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)))
          )
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ViewerActionButton(
          icon = if (currentPhoto.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
          label = if (currentPhoto.isFavorite) "Saved" else "Favorite",
          tint = if (currentPhoto.isFavorite) Color(0xFFFF8F75) else Color.White,
          onClick = { onToggleFavorite(currentPhoto.id) },
        )
        ViewerActionButton(
          icon = Icons.Rounded.DriveFileMove,
          label = "Move",
          tint = Color.White,
          onClick = { onMoveToAlbum(currentPhoto.id) },
        )
        ViewerActionButton(
          icon = if (currentPhoto.isHidden || isHiddenContext) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
          label = if (currentPhoto.isHidden || isHiddenContext) "Unhide" else "Hide",
          tint = Color.White,
          onClick = {
            val nextHidden = !(currentPhoto.isHidden || isHiddenContext)
            onToggleHidden(currentPhoto.id, nextHidden)
            if (photos.size <= 1) onBack()
          },
        )
        if (kpopMemberId != null && onSetAsMemberAvatar != null) {
          ViewerActionButton(
            icon = Icons.Rounded.Image,
            label = "Cover",
            tint = Color.White,
            onClick = { onSetAsMemberAvatar(kpopMemberId, currentPhoto.id) },
          )
        } else if (albumId != null) {
          ViewerActionButton(
            icon = Icons.Rounded.Image,
            label = "Cover",
            tint = Color.White,
            onClick = { onSetAsCover(albumId, currentPhoto.id) },
          )
        }
        ViewerActionButton(
          icon = Icons.Rounded.DeleteOutline,
          label = "Delete",
          tint = Color(0xFFFF9B8F),
          onClick = {
            onDeletePhoto(currentPhoto.id)
            if (photos.size <= 1) onBack()
          },
        )
      }
    }
  }

  if (showInfoSheet) {
    var title by remember(currentPhoto.id) { mutableStateOf(currentPhoto.title) }
    var note by remember(currentPhoto.id) { mutableStateOf(currentPhoto.note) }
    ModalBottomSheet(
      onDismissRequest = { showInfoSheet = false },
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Details", style = MaterialTheme.typography.headlineSmall)
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(dateFormatter.format(Date(currentPhoto.dateTaken)), style = MaterialTheme.typography.bodyMedium)
            Text(
              "${currentPhoto.dimensionsLabel} · ${currentPhoto.sizeLabel}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Title") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Caption or note") },
          minLines = 2,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = {
            onUpdateDetails(currentPhoto.id, title, note)
            showInfoSheet = false
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Save Details")
        }
      }
    }
  }
}

@Composable
private fun VideoPlayerPage(
  photo: PhotoEntity,
  isActivePage: Boolean,
  chromeVisible: Boolean,
  isMuted: Boolean,
  onToggleChrome: () -> Unit,
  onToggleMute: () -> Unit,
) {
  val parsedUri = remember(photo.uriString) {
    photo.uriString?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
  }

  var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
  var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
  var isPrepared by remember(photo.id) { mutableStateOf(false) }
  var isPlaying by remember(photo.id) { mutableStateOf(false) }
  var playbackError by remember(photo.id) { mutableStateOf(parsedUri == null) }
  var durationMs by remember(photo.id) { mutableIntStateOf(0) }
  var positionMs by remember(photo.id) { mutableIntStateOf(0) }
  var isScrubbing by remember { mutableStateOf(false) }
  var scrubPositionMs by remember { mutableFloatStateOf(0f) }

  // Apply mute state to active MediaPlayer
  LaunchedEffect(mediaPlayerRef, isMuted, isPrepared) {
    val mp = mediaPlayerRef ?: return@LaunchedEffect
    runCatching {
      val vol = if (isMuted) 0f else 1f
      mp.setVolume(vol, vol)
    }
  }

  // Auto-play active page, pause when scrolled away
  LaunchedEffect(videoViewRef, isActivePage, isPrepared) {
    val vv = videoViewRef ?: return@LaunchedEffect
    if (!isPrepared) return@LaunchedEffect
    runCatching {
      if (isActivePage) {
        if (!vv.isPlaying) {
          vv.start()
          isPlaying = true
        }
      } else {
        if (vv.isPlaying) {
          vv.pause()
        }
        isPlaying = false
      }
    }
  }

  // Poll video playback position while active and playing
  LaunchedEffect(videoViewRef, isPlaying, isScrubbing, isActivePage) {
    while (isPlaying && !isScrubbing && isActivePage) {
      val vv = videoViewRef
      if (vv != null) {
        runCatching {
          positionMs = vv.currentPosition.coerceAtLeast(0)
          if (durationMs <= 0 && vv.duration > 0) durationMs = vv.duration
        }
      }
      delay(200L)
    }
  }

  DisposableEffect(photo.id) {
    onDispose {
      runCatching {
        videoViewRef?.pause()
        videoViewRef?.stopPlayback()
      }
      mediaPlayerRef = null
      videoViewRef = null
    }
  }

  fun togglePlayPause() {
    val vv = videoViewRef ?: return
    if (!isPrepared || playbackError) return
    runCatching {
      if (vv.isPlaying) {
        vv.pause()
        isPlaying = false
      } else {
        vv.start()
        isPlaying = true
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF07090D))
      .clickable(
        interactionSource = null,
        indication = null,
        onClick = onToggleChrome,
      ),
    contentAlignment = Alignment.Center,
  ) {
    if (playbackError || parsedUri == null) {
      PhotoThumbnail(
        photo = photo,
        contentDescription = photo.title,
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize(),
      )
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.72f),
      ) {
        Text(
          text = "Unable to play this video",
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
      }
    } else {
      AndroidView(
        factory = { ctx ->
          VideoView(ctx).apply {
            setOnPreparedListener { mp ->
              mediaPlayerRef = mp
              mp.isLooping = true
              val vol = if (isMuted) 0f else 1f
              runCatching { mp.setVolume(vol, vol) }
              durationMs = mp.duration.coerceAtLeast(0)
              isPrepared = true
              playbackError = false
              if (isActivePage) {
                start()
                isPlaying = true
              }
            }
            setOnCompletionListener {
              isPlaying = false
              positionMs = durationMs
            }
            setOnErrorListener { _, _, _ ->
              playbackError = true
              isPlaying = false
              true
            }
            setVideoURI(parsedUri)
            videoViewRef = this
          }
        },
        update = { view ->
          videoViewRef = view
        },
        modifier = Modifier.fillMaxSize(),
      )

      // Thumbnail behind until first frame is ready
      if (!isPrepared) {
        PhotoThumbnail(
          photo = photo,
          contentDescription = photo.title,
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
      }

      // Center play/pause overlay (Samsung Gallery style)
      AnimatedVisibility(
        visible = chromeVisible || !isPlaying,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        Surface(
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.48f),
          modifier = Modifier
            .size(68.dp)
            .testTag("video_center_play_pause")
            .clickable { togglePlayPause() },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = if (isPlaying) "Pause video" else "Play video",
              tint = Color.White,
              modifier = Modifier.size(38.dp),
            )
          }
        }
      }

      // Bottom scrubber & sound controls docked cleanly above the action bar
      AnimatedVisibility(
        visible = chromeVisible && isPrepared,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(bottom = 84.dp, start = 16.dp, end = 16.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color.Black.copy(alpha = 0.56f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            val safeDuration = durationMs.coerceAtLeast(1).toFloat()
            val sliderValue = (if (isScrubbing) scrubPositionMs else positionMs.toFloat())
              .coerceIn(0f, safeDuration)

            Slider(
              value = sliderValue,
              onValueChange = { next ->
                isScrubbing = true
                scrubPositionMs = next
              },
              onValueChangeFinished = {
                val target = scrubPositionMs.toInt().coerceIn(0, durationMs.coerceAtLeast(0))
                runCatching { videoViewRef?.seekTo(target) }
                positionMs = target
                isScrubbing = false
              },
              valueRange = 0f..safeDuration,
              colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.32f),
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("video_seek_slider"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                IconButton(
                  onClick = { togglePlayPause() },
                  modifier = Modifier.testTag("video_bar_play_pause"),
                ) {
                  Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White,
                  )
                }
                Text(
                  text = "${formatVideoTime(sliderValue.toInt())} / ${formatVideoTime(durationMs)}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Medium,
                  color = Color.White,
                )
              }

              IconButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("video_mute_toggle"),
              ) {
                Icon(
                  imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                  contentDescription = if (isMuted) "Unmute video" else "Mute video",
                  tint = Color.White,
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun formatVideoTime(ms: Int): String {
  val totalSeconds = (ms / 1000).coerceAtLeast(0)
  val hours = totalSeconds / 3600
  val minutes = (totalSeconds % 3600) / 60
  val seconds = totalSeconds % 60
  return if (hours > 0) {
    String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
  }
}

@Composable
private fun ViewerActionButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  tint: Color,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 6.dp),
  ) {
    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
    Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.9f))
  }
}
