package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.PhotoEntity

@Composable
fun PhotoThumbnail(
  photo: PhotoEntity?,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
) {
  val context = LocalContext.current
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

  if (model == null) {
    Box(
      modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.PhotoLibrary,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.size(28.dp),
      )
    }
  } else {
    AsyncImage(
      model = ImageRequest.Builder(context)
        .data(model)
        .crossfade(true)
        .build(),
      contentDescription = contentDescription,
      contentScale = contentScale,
      modifier = modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surfaceVariant),
    )
  }
}
