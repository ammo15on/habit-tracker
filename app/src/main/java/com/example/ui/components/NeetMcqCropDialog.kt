package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.util.McqDiagramStorage
import java.io.File

/**
 * Interactive full-screen crop dialog allowing precise diagram extraction from any
 * source PDF page image or Photo Picker image.
 */
@Composable
fun NeetDiagramCropDialog(
  sourceImagePath: String,
  initialLeft: Float = 0.08f,
  initialTop: Float = 0.20f,
  initialRight: Float = 0.92f,
  initialBottom: Float = 0.75f,
  onCropped: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val bitmap: Bitmap? = remember(sourceImagePath) {
    McqDiagramStorage.decodeFileBitmap(sourceImagePath, maxDim = 1800)
  }

  var left by remember(sourceImagePath, initialLeft) { mutableFloatStateOf(initialLeft.coerceIn(0f, 0.90f)) }
  var right by remember(sourceImagePath, initialRight) { mutableFloatStateOf(initialRight.coerceIn(left + 0.08f, 1f)) }
  var top by remember(sourceImagePath, initialTop) { mutableFloatStateOf(initialTop.coerceIn(0f, 0.90f)) }
  var bottom by remember(sourceImagePath, initialBottom) { mutableFloatStateOf(initialBottom.coerceIn(top + 0.08f, 1f)) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
      color = MaterialTheme.colorScheme.background
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 14.dp, vertical = 8.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Default.Crop,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary
            )
            Text(
              " Crop Diagram",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("crop_cancel_btn")) {
            Icon(Icons.Default.Close, contentDescription = "Close crop dialog")
          }
        }

        if (bitmap == null) {
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            contentAlignment = Alignment.Center
          ) {
            Text(
              "Could not load image for cropping.",
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        } else {
          val aspect = remember(bitmap) {
            (bitmap.width.toFloat() / bitmap.height.toFloat()).coerceIn(0.4f, 2.2f)
          }
          Column(
            modifier = Modifier
              .weight(1f)
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black),
              contentAlignment = Alignment.Center
            ) {
              Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Source page for diagram crop",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
              )
              val accent = MaterialTheme.colorScheme.primary
              Canvas(modifier = Modifier.fillMaxSize()) {
                val lx = left * size.width
                val rx = right * size.width
                val ty = top * size.height
                val by = bottom * size.height
                val shade = Color.Black.copy(alpha = 0.58f)
                // Shaded regions outside the crop frame
                drawRect(shade, Offset(0f, 0f), Size(size.width, ty))
                drawRect(shade, Offset(0f, by), Size(size.width, size.height - by))
                drawRect(shade, Offset(0f, ty), Size(lx, by - ty))
                drawRect(shade, Offset(rx, ty), Size(size.width - rx, by - ty))
                // Bright crop border
                drawRect(
                  color = accent,
                  topLeft = Offset(lx, ty),
                  size = Size(rx - lx, by - ty),
                  style = Stroke(width = 3.dp.toPx())
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = Color.Transparent,
              border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
              )
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
              ) {
                Text(
                  "Adjust Crop Edges",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                CropEdgeSlider("Top", top) { v -> top = v.coerceIn(0f, bottom - 0.08f) }
                CropEdgeSlider("Bottom", bottom) { v -> bottom = v.coerceIn(top + 0.08f, 1f) }
                CropEdgeSlider("Left", left) { v -> left = v.coerceIn(0f, right - 0.08f) }
                CropEdgeSlider("Right", right) { v -> right = v.coerceIn(left + 0.08f, 1f) }
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            OutlinedButton(
              onClick = {
                left = 0f
                top = 0f
                right = 1f
                bottom = 1f
              },
              modifier = Modifier
                .weight(1f)
                .testTag("crop_reset_btn")
            ) {
              Icon(Icons.Default.RestartAlt, contentDescription = null)
              Text(" Full Image")
            }
            Button(
              onClick = {
                val cropped = McqDiagramStorage.cropBitmap(bitmap, left, top, right, bottom)
                val savedPath = McqDiagramStorage.saveBitmap(context, cropped, prefix = "diag", quality = 90)
                if (cropped !== bitmap) cropped.recycle()
                onCropped(savedPath)
              },
              modifier = Modifier
                .weight(1f)
                .testTag("crop_save_btn")
            ) {
              Icon(Icons.Default.Check, contentDescription = null)
              Text(" Use Crop")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CropEdgeSlider(
  label: String,
  value: Float,
  onValueChange: (Float) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      label,
      fontSize = 12.sp,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(end = 8.dp)
    )
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = 0f..1f,
      modifier = Modifier.weight(1f)
    )
  }
}

/**
 * Full-screen pinch-to-zoom diagram preview used inside Test Mode and Chapter Editor.
 */
@Composable
fun NeetDiagramZoomDialog(
  diagramPath: String,
  title: String = "Diagram Preview",
  onDismiss: () -> Unit
) {
  var scale by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }
  val state = rememberTransformableState { zoomChange, panChange, _ ->
    scale = (scale * zoomChange).coerceIn(1f, 4f)
    if (scale > 1f) {
      offset = Offset(
        (offset.x + panChange.x).coerceIn(-600f, 600f),
        (offset.y + panChange.y).coerceIn(-600f, 600f)
      )
    } else {
      offset = Offset.Zero
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
      color = Color.Black.copy(alpha = 0.96f)
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
          model = File(diagramPath),
          contentDescription = title,
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .graphicsLayer {
              scaleX = scale
              scaleY = scale
              translationX = offset.x
              translationY = offset.y
            }
            .transformable(state = state)
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .align(Alignment.TopCenter),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
          )
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("zoom_close_btn")) {
            Icon(Icons.Default.Close, contentDescription = "Close preview", tint = Color.White)
          }
        }
        Text(
          text = "Pinch to zoom • Drag to pan",
          color = Color.White.copy(alpha = 0.65f),
          fontSize = 12.sp,
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 18.dp)
        )
      }
    }
  }
}
