package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.MediaTypeFilter
import com.example.data.PhotoEntity
import com.example.data.PhotoSortOrder
import com.example.data.isVideoMedia
import kotlin.math.roundToInt

class GridDragReorderState(
  private val gridState: LazyGridState,
  private val haptic: HapticFeedback,
  private val isDraggableKey: (Any) -> Boolean,
  private val onSwap: (fromKey: Any, toKey: Any) -> Unit,
  private val onDragComplete: () -> Unit,
) {
  var draggingKey by mutableStateOf<Any?>(null)
    private set

  private var draggingItemInitialOffset by mutableStateOf(IntOffset.Zero)
  private var accumulatedDrag by mutableStateOf(Offset.Zero)

  val dragTranslation: Offset
    get() {
      val key = draggingKey ?: return Offset.Zero
      val currentItem = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
        ?: return accumulatedDrag
      return Offset(
        x = (draggingItemInitialOffset.x + accumulatedDrag.x) - currentItem.offset.x,
        y = (draggingItemInitialOffset.y + accumulatedDrag.y) - currentItem.offset.y,
      )
    }

  private fun findItemAt(position: Offset): LazyGridItemInfo? {
    return gridState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
      isDraggableKey(item.key) &&
        position.x >= item.offset.x &&
        position.x <= item.offset.x + item.size.width &&
        position.y >= item.offset.y &&
        position.y <= item.offset.y + item.size.height
    }
  }

  fun onDragStart(offset: Offset) {
    val item = findItemAt(offset) ?: return
    draggingKey = item.key
    draggingItemInitialOffset = item.offset
    accumulatedDrag = Offset.Zero
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  fun onDrag(delta: Offset) {
    val key = draggingKey ?: return
    accumulatedDrag += delta

    val currentItem = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return
    val center = Offset(
      x = draggingItemInitialOffset.x + accumulatedDrag.x + currentItem.size.width / 2f,
      y = draggingItemInitialOffset.y + accumulatedDrag.y + currentItem.size.height / 2f,
    )

    val targetItem = gridState.layoutInfo.visibleItemsInfo.firstOrNull { candidate ->
      candidate.key != key &&
        isDraggableKey(candidate.key) &&
        center.x >= candidate.offset.x &&
        center.x <= candidate.offset.x + candidate.size.width &&
        center.y >= candidate.offset.y &&
        center.y <= candidate.offset.y + candidate.size.height
    }

    if (targetItem != null) {
      onSwap(key, targetItem.key)
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
  }

  fun onDragEnd() {
    val hadDrag = draggingKey != null
    draggingKey = null
    accumulatedDrag = Offset.Zero
    draggingItemInitialOffset = IntOffset.Zero
    if (hadDrag) {
      onDragComplete()
    }
  }
}

fun Modifier.gridLongPressReorder(
  state: GridDragReorderState,
  enabled: Boolean = true,
): Modifier {
  if (!enabled) return this
  return this.pointerInput(state, enabled) {
    detectDragGesturesAfterLongPress(
      onDragStart = { offset -> state.onDragStart(offset) },
      onDragEnd = { state.onDragEnd() },
      onDragCancel = { state.onDragEnd() },
      onDrag = { change, dragAmount ->
        change.consume()
        state.onDrag(dragAmount)
      },
    )
  }
}

fun Modifier.dragReorderItem(
  key: Any,
  state: GridDragReorderState,
): Modifier {
  val isDragged = state.draggingKey == key
  if (!isDragged) return this
  val translation = state.dragTranslation
  return this
    .zIndex(10f)
    .graphicsLayer {
      translationX = translation.x
      translationY = translation.y
      scaleX = 1.05f
      scaleY = 1.05f
      shadowElevation = 18f
      alpha = 0.94f
    }
}

fun <T> MutableList<T>.swapByKey(
  fromKey: Any,
  toKey: Any,
  keySelector: (T) -> Any,
): Boolean {
  val fromIdx = indexOfFirst { keySelector(it) == fromKey }
  val toIdx = indexOfFirst { keySelector(it) == toKey }
  if (fromIdx == -1 || toIdx == -1 || fromIdx == toIdx) return false
  val item = removeAt(fromIdx)
  add(toIdx, item)
  return true
}

/**
 * Compact filter menu icon placed right beside the 3-dot overflow menu.
 * Tapping an active Photos/Videos filter turns filters back off (All).
 */
@Composable
fun MediaTypeFilterMenuButton(
  selected: MediaTypeFilter,
  items: List<PhotoEntity>,
  onSelect: (MediaTypeFilter) -> Unit,
  sortOrder: PhotoSortOrder? = null,
  onSelectSort: ((PhotoSortOrder) -> Unit)? = null,
  onDarkScrim: Boolean = false,
  testTag: String = "media_filter_menu_button",
) {
  var expanded by remember { mutableStateOf(false) }
  val photoCount = remember(items) { items.count { !it.isVideoMedia() } }
  val videoCount = remember(items) { items.count { it.isVideoMedia() } }
  val isActive = selected != MediaTypeFilter.ALL

  Box {
    IconButton(
      onClick = { expanded = true },
      modifier = Modifier.testTag(testTag),
    ) {
      if (onDarkScrim) {
        Box {
          Surface(
            shape = CircleShape,
            color = if (isActive) Color.White else Color.Black.copy(alpha = 0.4f),
          ) {
            Icon(
              Icons.Rounded.FilterList,
              contentDescription = if (isActive) "Filter and sort active" else "Filter and sort media",
              tint = if (isActive) Color.Black else Color.White,
              modifier = Modifier.padding(8.dp),
            )
          }
        }
      } else {
        Box {
          Icon(
            Icons.Rounded.FilterList,
            contentDescription = if (isActive) "Filter and sort active" else "Filter and sort media",
            tint = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (isActive) {
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 2.dp, y = (-2).dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface),
            )
          }
        }
      }
    }

    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
    ) {
      MediaTypeFilter.entries.forEach { filter ->
        val count = when (filter) {
          MediaTypeFilter.ALL -> items.size
          MediaTypeFilter.PHOTOS -> photoCount
          MediaTypeFilter.VIDEOS -> videoCount
        }
        val isSelected = selected == filter
        DropdownMenuItem(
          text = {
            Text(
              text = "${filter.label} ($count)",
              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            )
          },
          trailingIcon = {
            if (isSelected) {
              Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            }
          },
          onClick = {
            expanded = false
            val next = if (isSelected && filter != MediaTypeFilter.ALL) MediaTypeFilter.ALL else filter
            onSelect(next)
          },
          modifier = Modifier.testTag("${testTag}_${filter.name.lowercase()}"),
        )
      }

      if (sortOrder != null && onSelectSort != null) {
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text(
          text = "Sort by",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
        PhotoSortOrder.entries.forEach { order ->
          val isSelected = sortOrder == order
          DropdownMenuItem(
            text = {
              Text(
                text = order.label,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
              )
            },
            trailingIcon = {
              if (isSelected) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            },
            onClick = {
              expanded = false
              onSelectSort(order)
            },
            modifier = Modifier.testTag("${testTag}_sort_${order.name.lowercase()}"),
          )
        }
      }
    }
  }
}
