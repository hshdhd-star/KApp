package com.example.ui.components

import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.example.data.PhotoEntity
import com.example.data.isVideoMedia

private val KNOWN_IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp", "avif")
private val KNOWN_VIDEO_EXTS = setOf("mp4", "mkv", "mov", "webm", "3gp", "avi", "m4v", "ts")

private fun resolveExtensionBadge(photo: PhotoEntity?, mimeType: String?): String {
  if (photo == null) return "EMPTY"
  val uriTail = photo.uriString?.substringAfterLast('/')?.substringBefore('?')
  val fromUri = uriTail?.takeIf { '.' in it }?.substringAfterLast('.')?.lowercase()
  val fromTitle = photo.title.takeIf { '.' in it }?.substringAfterLast('.')?.lowercase()
  val fromMime = mimeType?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }?.lowercase()
  val ext = listOfNotNull(fromUri, fromTitle, fromMime)
    .firstOrNull { it.length in 2..5 && it.all { ch -> ch.isLetterOrDigit() } }
  return when {
    ext != null -> ext.uppercase()
    photo.isVideoMedia() -> "VIDEO"
    else -> "FILE"
  }
}

@Composable
fun PhotoThumbnail(
  photo: PhotoEntity?,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
) {
  val context = LocalContext.current
  val isVideo = remember(photo?.id, photo?.uriString, photo?.dimensionsLabel, photo?.title) {
    photo?.isVideoMedia() == true
  }
  val model = remember(photo?.uriString, photo?.drawableResName) {
    when {
      photo == null -> null
      !photo.uriString.isNullOrBlank() -> photo.uriString
      !photo.drawableResName.isNullOrBlank() -> {
        val resId = context.resources.getIdentifier(photo.drawableResName, "drawable", context.packageName)
        if (resId != 0) resId else null
      }
      else -> null
    }
  }
  val mimeType = remember(photo?.uriString) {
    photo?.uriString?.takeIf { it.isNotBlank() }?.let { uriStr ->
      runCatching { context.contentResolver.getType(Uri.parse(uriStr)) }.getOrNull()
    }
  }
  val extensionBadge = remember(photo?.id, photo?.uriString, photo?.title, mimeType, isVideo) {
    resolveExtensionBadge(photo, mimeType)
  }

  var loadFailed by remember(model) { mutableStateOf(false) }

  if (model == null || loadFailed) {
    val isImageFallback = extensionBadge.lowercase() in KNOWN_IMAGE_EXTS
    val isVideoFallback = isVideo || extensionBadge.lowercase() in KNOWN_VIDEO_EXTS
    val icon = when {
      isVideoFallback -> Icons.Rounded.Videocam
      photo == null || isImageFallback -> Icons.Rounded.PhotoLibrary
      else -> Icons.Rounded.InsertDriveFile
    }
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.size(28.dp),
        )
        if (photo != null && loadFailed) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f),
          ) {
            Text(
              text = extensionBadge,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }
    }
  } else {
    val request = remember(model, isVideo, context) {
      ImageRequest.Builder(context)
        .data(model)
        .crossfade(true)
        .apply {
          if (isVideo) {
            // Grab a crisp still frame slightly after 0s to avoid blank fade-in frames
            videoFramePercent(0.08)
          }
        }
        .build()
    }
    AsyncImage(
      model = request,
      contentDescription = contentDescription,
      contentScale = contentScale,
      onError = { loadFailed = true },
      onSuccess = { loadFailed = false },
      modifier = modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surfaceVariant),
    )
  }
}
