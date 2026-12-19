package com.example.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Local per-album pinch-to-zoom column state.
 * Lives only inside the album composable so it automatically resets to [initialColumns]
 * (3 columns by default) whenever the user leaves the album.
 */
@Stable
class PinchGridZoomState(
  val initialColumns: Int = 3,
  val minColumns: Int = 2,
  val maxColumns: Int = 5,
) {
  var columns by mutableIntStateOf(initialColumns.coerceIn(minColumns, maxColumns))

  fun stepZoomIn(): Boolean {
    val next = (columns - 1).coerceAtLeast(minColumns)
    if (next == columns) return false
    columns = next
    return true
  }

  fun stepZoomOut(): Boolean {
    val next = (columns + 1).coerceAtMost(maxColumns)
    if (next == columns) return false
    columns = next
    return true
  }
}

@Composable
fun rememberPinchGridZoomState(
  initialColumns: Int = 3,
  minColumns: Int = 2,
  maxColumns: Int = 5,
): PinchGridZoomState {
  return remember(initialColumns, minColumns, maxColumns) {
    PinchGridZoomState(
      initialColumns = initialColumns,
      minColumns = minColumns,
      maxColumns = maxColumns,
    )
  }
}

/**
 * Two-finger pinch modifier that resizes album grid columns between [minColumns] and [maxColumns].
 * Watches events only when 2+ pointers are down so single-finger scrolling, tapping, and
 * long-press selection/reordering continue working completely unobstructed.
 */
fun Modifier.pinchGridZoom(
  state: PinchGridZoomState,
  enabled: Boolean = true,
  haptic: HapticFeedback? = null,
): Modifier {
  if (!enabled) return this
  return this.pointerInput(state, enabled) {
    awaitEachGesture {
      awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
      var scaleAccum = 1f
      var activePinch = false
      do {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        val pressedCount = event.changes.count { it.pressed }
        if (pressedCount >= 2) {
          activePinch = true
          val zoom = event.calculateZoom()
          if (zoom != 1f && zoom.isFinite()) {
            scaleAccum *= zoom
            if (scaleAccum >= 1.22f) {
              if (state.stepZoomIn()) {
                haptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              scaleAccum = 1f
            } else if (scaleAccum <= 0.80f) {
              if (state.stepZoomOut()) {
                haptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              scaleAccum = 1f
            }
          }
          event.changes.forEach { it.consume() }
        } else if (activePinch) {
          scaleAccum = 1f
          activePinch = false
        }
      } while (event.changes.any { it.pressed })
    }
  }
}
