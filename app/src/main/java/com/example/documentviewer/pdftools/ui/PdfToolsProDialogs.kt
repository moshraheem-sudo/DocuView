package com.example.documentviewer.pdftools.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.documentviewer.model.DocumentDescriptor
import com.example.documentviewer.pdftools.PdfToolsUiState
import com.example.documentviewer.pdftools.WatermarkMode
import com.example.documentviewer.pdftools.WatermarkPosition
import com.example.ui.theme.PdfAccent
import com.example.ui.theme.SupportFullGreen
import kotlin.math.roundToInt

@Composable
internal fun UnlockPdfToolBody(
  state: PdfToolsUiState,
  libraryDocuments: List<DocumentDescriptor>,
  onPickPdfFromDevice: () -> Unit,
  onPickPdfFromLibrary: (DocumentDescriptor) -> Unit,
  onPasswordChange: (String) -> Unit,
  onOutputNameChange: (String) -> Unit,
  onRunUnlock: () -> Unit
) {
  val isEncrypted = state.inspection?.isPasswordProtected == true
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    PdfSourcePickerBlock(
      selectedName = state.sourcePdfName.takeIf { state.sourcePdfFile != null },
      selectedPages = state.inspection?.pageCount ?: 0,
      libraryDocuments = libraryDocuments,
      onPickFromDevice = onPickPdfFromDevice,
      onPickFromLibrary = onPickPdfFromLibrary
    )

    if (state.sourcePdfFile != null) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isEncrypted) {
          MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
        } else {
          SupportFullGreen.copy(alpha = 0.14f)
        },
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Outlined.LockOpen,
            contentDescription = null,
            tint = if (isEncrypted) MaterialTheme.colorScheme.tertiary else SupportFullGreen,
            modifier = Modifier.size(18.dp)
          )
          Text(
            text = stringResource(
              if (isEncrypted) R.string.tool_unlock_protected_badge
              else R.string.tool_unlock_not_protected_badge
            ),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (isEncrypted) MaterialTheme.colorScheme.onTertiaryContainer else SupportFullGreen
          )
        }
      }

      OutlinedTextField(
        value = state.unlockPassword,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.tool_unlock_password_label)) },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tool_unlock_password_input")
      )

      OutlinedTextField(
        value = state.unlockOutputName,
        onValueChange = onOutputNameChange,
        label = { Text(stringResource(R.string.tool_output_name_label)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      )

      Button(
        onClick = onRunUnlock,
        enabled = !state.isProcessing,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("tool_run_unlock_button")
      ) {
        Icon(Icons.Outlined.LockOpen, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.tool_unlock_action_btn))
      }
    }
  }
}

@Composable
internal fun ProtectPdfToolBody(
  state: PdfToolsUiState,
  libraryDocuments: List<DocumentDescriptor>,
  onPickPdfFromDevice: () -> Unit,
  onPickPdfFromLibrary: (DocumentDescriptor) -> Unit,
  onPasswordChange: (String) -> Unit,
  onConfirmPasswordChange: (String) -> Unit,
  onDisallowCopyPrintChange: (Boolean) -> Unit,
  onOutputNameChange: (String) -> Unit,
  onRunProtect: () -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    PdfSourcePickerBlock(
      selectedName = state.sourcePdfName.takeIf { state.sourcePdfFile != null },
      selectedPages = state.inspection?.pageCount ?: 0,
      libraryDocuments = libraryDocuments,
      onPickFromDevice = onPickPdfFromDevice,
      onPickFromLibrary = onPickPdfFromLibrary
    )

    if (state.sourcePdfFile != null && state.inspection?.isPasswordProtected != true) {
      OutlinedTextField(
        value = state.protectPassword,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.tool_protect_password_label)) },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tool_protect_password_input")
      )

      OutlinedTextField(
        value = state.protectConfirmPassword,
        onValueChange = onConfirmPasswordChange,
        label = { Text(stringResource(R.string.tool_protect_confirm_label)) },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tool_protect_confirm_input")
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .clickable { onDisallowCopyPrintChange(!state.protectDisallowCopyPrint) }
          .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Checkbox(
          checked = state.protectDisallowCopyPrint,
          onCheckedChange = onDisallowCopyPrintChange
        )
        Text(
          text = stringResource(R.string.tool_protect_disallow_copy),
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.weight(1f)
        )
      }

      OutlinedTextField(
        value = state.protectOutputName,
        onValueChange = onOutputNameChange,
        label = { Text(stringResource(R.string.tool_output_name_label)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      )

      Button(
        onClick = onRunProtect,
        enabled = !state.isProcessing,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("tool_run_protect_button")
      ) {
        Icon(Icons.Outlined.Lock, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.tool_protect_action_btn))
      }
    }
  }
}

@Composable
internal fun WatermarkPdfToolBody(
  state: PdfToolsUiState,
  libraryDocuments: List<DocumentDescriptor>,
  onPickPdfFromDevice: () -> Unit,
  onPickPdfFromLibrary: (DocumentDescriptor) -> Unit,
  onModeChange: (WatermarkMode) -> Unit,
  onTextChange: (String) -> Unit,
  onColorChange: (Int) -> Unit,
  onBoldChange: (Boolean) -> Unit,
  onPickImage: () -> Unit,
  onOpacityChange: (Float) -> Unit,
  onScaleChange: (Float) -> Unit,
  onRotationChange: (Int) -> Unit,
  onPositionChange: (WatermarkPosition) -> Unit,
  onPageRangeChange: (String) -> Unit,
  onOutputNameChange: (String) -> Unit,
  onRunApplyWatermark: () -> Unit
) {
  val totalPages = state.inspection?.pageCount ?: 1
  val palette = listOf(
    AndroidColor.parseColor("#B91C1C"),
    AndroidColor.parseColor("#1D4ED8"),
    AndroidColor.parseColor("#0F766E"),
    AndroidColor.parseColor("#475569"),
    AndroidColor.parseColor("#111827")
  )

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    PdfSourcePickerBlock(
      selectedName = state.sourcePdfName.takeIf { state.sourcePdfFile != null },
      selectedPages = state.inspection?.pageCount ?: 0,
      libraryDocuments = libraryDocuments,
      onPickFromDevice = onPickPdfFromDevice,
      onPickFromLibrary = onPickPdfFromLibrary
    )

    if (state.sourcePdfFile != null && state.inspection?.isPasswordProtected != true) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          selected = state.watermarkMode == WatermarkMode.TEXT,
          onClick = { onModeChange(WatermarkMode.TEXT) },
          label = { Text(stringResource(R.string.tool_watermark_type_text), maxLines = 1, softWrap = false) }
        )
        FilterChip(
          selected = state.watermarkMode == WatermarkMode.IMAGE,
          onClick = { onModeChange(WatermarkMode.IMAGE) },
          label = { Text(stringResource(R.string.tool_watermark_type_image), maxLines = 1, softWrap = false) }
        )
      }

      if (state.watermarkMode == WatermarkMode.TEXT) {
        OutlinedTextField(
          value = state.watermarkText,
          onValueChange = onTextChange,
          placeholder = { Text(stringResource(R.string.tool_watermark_text_default)) },
          label = { Text(stringResource(R.string.tool_watermark_text_label)) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_watermark_text_input")
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = stringResource(R.string.tool_watermark_color_label),
              style = MaterialTheme.typography.labelLarge
            )
            palette.forEach { colorInt ->
              val isSelected = state.watermarkTextColorInt == colorInt
              Box(
                modifier = Modifier
                  .size(26.dp)
                  .clip(CircleShape)
                  .background(Color(colorInt))
                  .border(
                    width = if (isSelected) 3.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                    shape = CircleShape
                  )
                  .clickable { onColorChange(colorInt) }
              )
            }
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable { onBoldChange(!state.watermarkBold) }
          ) {
            Checkbox(checked = state.watermarkBold, onCheckedChange = onBoldChange)
            Text(stringResource(R.string.tool_watermark_bold), style = MaterialTheme.typography.bodySmall)
          }
        }
      } else {
        OutlinedButton(
          onClick = onPickImage,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("tool_watermark_pick_image_btn")
        ) {
          Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (state.watermarkImageUri == null) {
              stringResource(R.string.tool_watermark_pick_image)
            } else {
              "${stringResource(R.string.tool_watermark_change_image)}: ${state.watermarkImageName}"
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = stringResource(
            R.string.tool_watermark_opacity_label,
            (state.watermarkOpacity * 100f).roundToInt()
          ),
          style = MaterialTheme.typography.labelLarge
        )
        Slider(
          value = state.watermarkOpacity,
          onValueChange = onOpacityChange,
          valueRange = 0.05f..1.0f,
          modifier = Modifier.testTag("tool_watermark_opacity_slider")
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = stringResource(
            R.string.tool_watermark_scale_label,
            (state.watermarkScaleFraction * 100f).roundToInt()
          ),
          style = MaterialTheme.typography.labelLarge
        )
        Slider(
          value = state.watermarkScaleFraction,
          onValueChange = onScaleChange,
          valueRange = 0.15f..0.95f
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = stringResource(R.string.tool_watermark_rotation_label, state.watermarkRotationDeg),
          style = MaterialTheme.typography.labelLarge
        )
        Slider(
          value = state.watermarkRotationDeg.toFloat(),
          onValueChange = { onRotationChange(it.roundToInt()) },
          valueRange = -180f..180f
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          selected = state.watermarkPosition == WatermarkPosition.CENTER,
          onClick = { onPositionChange(WatermarkPosition.CENTER) },
          label = { Text(stringResource(R.string.tool_watermark_pos_center), maxLines = 1, softWrap = false) }
        )
        FilterChip(
          selected = state.watermarkPosition == WatermarkPosition.TILED,
          onClick = { onPositionChange(WatermarkPosition.TILED) },
          label = { Text(stringResource(R.string.tool_watermark_pos_tiled), maxLines = 1, softWrap = false) }
        )
        FilterChip(
          selected = state.watermarkPosition == WatermarkPosition.BOTTOM_CORNER,
          onClick = { onPositionChange(WatermarkPosition.BOTTOM_CORNER) },
          label = { Text(stringResource(R.string.tool_watermark_pos_corner), maxLines = 1, softWrap = false) }
        )
      }

      OutlinedTextField(
        value = state.watermarkPageRange,
        onValueChange = onPageRangeChange,
        label = { Text(stringResource(R.string.tool_split_range_hint, totalPages)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      )

      OutlinedTextField(
        value = state.watermarkOutputName,
        onValueChange = onOutputNameChange,
        label = { Text(stringResource(R.string.tool_output_name_label)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      )

      Button(
        onClick = onRunApplyWatermark,
        enabled = !state.isProcessing &&
          (state.watermarkMode == WatermarkMode.TEXT || state.watermarkImageUri != null),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("tool_run_watermark_button")
      ) {
        Icon(Icons.Outlined.BrandingWatermark, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.tool_watermark_action_btn))
      }
    }
  }
}

@Composable
internal fun OrganizePdfToolBody(
  state: PdfToolsUiState,
  libraryDocuments: List<DocumentDescriptor>,
  onPickPdfFromDevice: () -> Unit,
  onPickPdfFromLibrary: (DocumentDescriptor) -> Unit,
  onRotatePage: (Int) -> Unit,
  onRotateAll: () -> Unit,
  onMovePage: (Int, Int) -> Unit,
  onToggleRemove: (Int) -> Unit,
  onReset: () -> Unit,
  onOutputNameChange: (String) -> Unit,
  onRunOrganize: () -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    PdfSourcePickerBlock(
      selectedName = state.sourcePdfName.takeIf { state.sourcePdfFile != null },
      selectedPages = state.inspection?.pageCount ?: 0,
      libraryDocuments = libraryDocuments,
      onPickFromDevice = onPickPdfFromDevice,
      onPickFromLibrary = onPickPdfFromLibrary
    )

    if (state.sourcePdfFile != null &&
      state.inspection?.isPasswordProtected != true &&
      state.organizePages.isNotEmpty()
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = onRotateAll,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
        ) {
          Icon(Icons.Outlined.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.tool_organize_rotate_all), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = onReset,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.minimumInteractiveComponentSize()
        ) {
          Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(stringResource(R.string.tool_organize_restore), maxLines = 1, softWrap = false)
        }
      }

      state.organizePages.forEachIndexed { idx, item ->
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (item.isRemoved) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
          } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          },
          border = if (item.isRemoved) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            if (item.thumbnail != null) {
              Image(
                bitmap = item.thumbnail.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(width = 40.dp, height = 52.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .graphicsLayer { rotationZ = item.rotationDeg.toFloat() }
              )
            } else {
              Icon(
                Icons.Outlined.PictureAsPdf,
                contentDescription = null,
                tint = PdfAccent,
                modifier = Modifier.size(28.dp)
              )
            }

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${idx + 1}. ${stringResource(R.string.tool_page_label, item.originalPageNumber)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              if (item.rotationDeg != 0) {
                Text(
                  text = "${item.rotationDeg}°",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }

            IconButton(
              onClick = { onRotatePage(idx) },
              enabled = !item.isRemoved,
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(Icons.Outlined.RotateRight, contentDescription = stringResource(R.string.tool_organize_rotate_page), modifier = Modifier.size(18.dp))
            }
            IconButton(
              onClick = { onMovePage(idx, -1) },
              enabled = idx > 0,
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            IconButton(
              onClick = { onMovePage(idx, 1) },
              enabled = idx < state.organizePages.lastIndex,
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            IconButton(
              onClick = { onToggleRemove(idx) },
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(
                imageVector = if (item.isRemoved) Icons.Outlined.RestoreFromTrash else Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = if (item.isRemoved) SupportFullGreen else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }

      OutlinedTextField(
        value = state.organizeOutputName,
        onValueChange = onOutputNameChange,
        label = { Text(stringResource(R.string.tool_output_name_label)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      )

      val keptCount = state.organizePages.count { !it.isRemoved }
      Button(
        onClick = onRunOrganize,
        enabled = !state.isProcessing && keptCount > 0,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("tool_run_organize_button")
      ) {
        Text(stringResource(R.string.tool_organize_action_btn, keptCount))
      }
    }
  }
}
