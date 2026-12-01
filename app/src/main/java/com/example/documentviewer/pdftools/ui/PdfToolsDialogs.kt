package com.example.documentviewer.pdftools.ui

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.documentviewer.model.DocumentDescriptor
import com.example.documentviewer.model.DocumentFormat
import com.example.documentviewer.pdftools.CompressionLevel
import com.example.documentviewer.pdftools.PdfPageSizeMode
import com.example.documentviewer.pdftools.PdfToolCompletedState
import com.example.documentviewer.pdftools.PdfToolType
import com.example.documentviewer.pdftools.PdfToolsUiState
import com.example.documentviewer.pdftools.SplitModeType
import com.example.documentviewer.pdftools.WatermarkMode
import com.example.documentviewer.pdftools.WatermarkPosition
import com.example.documentviewer.ui.LocalAppLanguage
import com.example.documentviewer.ui.LocalizedModalContent
import com.example.ui.theme.PdfAccent
import com.example.ui.theme.SupportFullGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfToolWorkspaceSheet(
  state: PdfToolsUiState,
  libraryDocuments: List<DocumentDescriptor>,
  onDismiss: () -> Unit,
  onPickImages: () -> Unit,
  onRemoveImageAt: (Int) -> Unit,
  onMoveImageAt: (Int, Int) -> Unit,
  onImageOutputNameChange: (String) -> Unit,
  onImagePageSizeModeChange: (PdfPageSizeMode) -> Unit,
  onCreatePdfFromImages: () -> Unit,
  onPickPdfFromDevice: (PdfToolType) -> Unit,
  onPickPdfFromLibrary: (DocumentDescriptor, PdfToolType) -> Unit,
  onSplitModeChange: (SplitModeType) -> Unit,
  onSplitRangeChange: (String) -> Unit,
  onSplitChunkSizeChange: (Int) -> Unit,
  onSplitOutputNameChange: (String) -> Unit,
  onRunSplitPdf: () -> Unit,
  onToggleEmbeddedImage: (String) -> Unit,
  onTogglePageRemoval: (Int) -> Unit,
  onRunCleanPdf: () -> Unit,
  onCompressionLevelChange: (CompressionLevel) -> Unit,
  onRunCompressPdf: () -> Unit,
  onAddMergePdfs: () -> Unit,
  onAddAllLibraryPdfsToMerge: () -> Unit,
  onClearMergeItems: () -> Unit,
  onRemoveMergeItem: (Int) -> Unit,
  onMoveMergeItem: (Int, Int) -> Unit,
  onMergeOutputNameChange: (String) -> Unit,
  onRunMergePdfs: () -> Unit,
  onSwitchToUnlockCurrentPdf: () -> Unit = {},
  onUnlockPasswordChange: (String) -> Unit = {},
  onUnlockOutputNameChange: (String) -> Unit = {},
  onRunUnlockPdf: () -> Unit = {},
  onProtectPasswordChange: (String) -> Unit = {},
  onProtectConfirmPasswordChange: (String) -> Unit = {},
  onProtectDisallowCopyPrintChange: (Boolean) -> Unit = {},
  onProtectOutputNameChange: (String) -> Unit = {},
  onRunProtectPdf: () -> Unit = {},
  onWatermarkModeChange: (WatermarkMode) -> Unit = {},
  onWatermarkTextChange: (String) -> Unit = {},
  onWatermarkColorChange: (Int) -> Unit = {},
  onWatermarkBoldChange: (Boolean) -> Unit = {},
  onPickWatermarkImage: () -> Unit = {},
  onWatermarkOpacityChange: (Float) -> Unit = {},
  onWatermarkScaleChange: (Float) -> Unit = {},
  onWatermarkRotationChange: (Int) -> Unit = {},
  onWatermarkPositionChange: (WatermarkPosition) -> Unit = {},
  onWatermarkPageRangeChange: (String) -> Unit = {},
  onWatermarkOutputNameChange: (String) -> Unit = {},
  onRunApplyWatermark: () -> Unit = {},
  onRotateOrganizePage: (Int) -> Unit = {},
  onRotateAllOrganizePages: () -> Unit = {},
  onMoveOrganizePage: (Int, Int) -> Unit = { _, _ -> },
  onToggleRemoveOrganizePage: (Int) -> Unit = {},
  onResetOrganizePages: () -> Unit = {},
  onOrganizeOutputNameChange: (String) -> Unit = {},
  onRunOrganizePdf: () -> Unit = {},
  onOpenOutputDocument: (DocumentDescriptor) -> Unit,
  onSaveOutputCopy: (DocumentDescriptor) -> Unit
) {
  val activeTool = state.activeTool ?: return
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  BackHandler { onDismiss() }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState
  ) {
    LocalizedModalContent {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 690.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 6.dp)
          .testTag("pdf_tool_workspace_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = stringResource(
              when (activeTool) {
                PdfToolType.IMAGE_TO_PDF -> R.string.tool_image_to_pdf_title
                PdfToolType.SPLIT_PDF -> R.string.tool_split_pdf_title
                PdfToolType.CLEAN_IMAGES_PAGES -> R.string.tool_clean_pdf_title
                PdfToolType.COMPRESS_PDF -> R.string.tool_compress_pdf_title
                PdfToolType.MERGE_PDF -> R.string.tool_merge_pdf_title
                PdfToolType.UNLOCK_PDF -> R.string.tool_unlock_pdf_title
                PdfToolType.PROTECT_PDF -> R.string.tool_protect_pdf_title
                PdfToolType.WATERMARK_PDF -> R.string.tool_watermark_pdf_title
                PdfToolType.ORGANIZE_PDF -> R.string.tool_organize_pdf_title
              }
            ),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_close))
          }
        }

        if (state.isProcessing || state.isInspecting) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = stringResource(R.string.tool_processing),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary
            )
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
          }
        }

        state.errorMessage?.let { err ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = err,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp)
            )
          }
        }

        state.completedResult?.let { completed ->
          PdfOperationCompletedCard(
            completed = completed,
            onOpenDocument = onOpenOutputDocument,
            onSaveCopy = onSaveOutputCopy
          )
        }

        val showEncryptedBanner = state.sourcePdfFile != null &&
          state.inspection?.isPasswordProtected == true &&
          activeTool != PdfToolType.UNLOCK_PDF &&
          activeTool != PdfToolType.IMAGE_TO_PDF &&
          activeTool != PdfToolType.MERGE_PDF

        if (showEncryptedBanner) {
          EncryptedPdfPromptBanner(onSwitchToUnlock = onSwitchToUnlockCurrentPdf)
        }

        when (activeTool) {
          PdfToolType.IMAGE_TO_PDF -> ImageToPdfToolBody(
            state = state,
            onPickImages = onPickImages,
            onRemoveAt = onRemoveImageAt,
            onMoveAt = onMoveImageAt,
            onOutputNameChange = onImageOutputNameChange,
            onPageSizeModeChange = onImagePageSizeModeChange,
            onCreatePdf = onCreatePdfFromImages
          )

          PdfToolType.SPLIT_PDF -> SplitPdfToolBody(
            state = state,
            libraryDocuments = libraryDocuments,
            onPickPdfFromDevice = { onPickPdfFromDevice(PdfToolType.SPLIT_PDF) },
            onPickPdfFromLibrary = { doc -> onPickPdfFromLibrary(doc, PdfToolType.SPLIT_PDF) },
            onSplitModeChange = onSplitModeChange,
            onSplitRangeChange = onSplitRangeChange,
            onSplitChunkSizeChange = onSplitChunkSizeChange,
            onSplitOutputNameChange = onSplitOutputNameChange,
            onRunSplit = onRunSplitPdf
          )

          PdfToolType.CLEAN_IMAGES_PAGES -> CleanPdfToolBody(
            state = state,
            libraryDocuments = libraryDocuments,
            onPickPdfFromDevice = { onPickPdfFromDevice(PdfToolType.CLEAN_IMAGES_PAGES) },
            onPickPdfFromLibrary = { doc -> onPickPdfFromLibrary(doc, PdfToolType.CLEAN_IMAGES_PAGES) },
            onToggleEmbeddedImage = onToggleEmbeddedImage,
            onTogglePageRemoval = onTogglePageRemoval,
            onRunClean = onRunCleanPdf
          )

          PdfToolType.COMPRESS_PDF -> CompressPdfToolBody(
            state = state,
            libraryDocuments = libraryDocuments,
            onPickPdfFromDevice = { onPickPdfFromDevice(PdfToolType.COMPRESS_PDF) },
            onPickPdfFromLibrary = { doc -> onPickPdfFromLibrary(doc, PdfToolType.COMPRESS_PDF) },
            onCompressionLevelChange = onCompressionLevelChange,
            onRunCompress = onRunCompressPdf
          )

          PdfToolType.MERGE_PDF -> MergePdfToolBody(
            state = state,
            libraryDocuments = libraryDocuments,
            onAddMergePdfs = onAddMergePdfs,
            onAddAllLibraryPdfs = onAddAllLibraryPdfsToMerge,
            onClearAll = onClearMergeItems,
            onPickPdfFromLibrary = { doc -> onPickPdfFromLibrary(doc, PdfToolType.MERGE_PDF) },
            onRemoveAt = onRemoveMergeItem,
            onMoveAt = onMoveMergeItem,
            onOutputNameChange = onMergeOutputNameChange,
            onRunMerge = onRunMergePdfs
          )

          PdfToolType.UNLOCK_PDF -> UnlockPdfToolBody(
            state = state,
            libraryDocuments = libraryDocuments,
            onPickPdfFromDevice = { onPickPdfFromDevice(PdfToolType.UNLOCK_PDF) },
            onPickPdfFromLibrary = { doc -> onPickPdfFromLibrary(doc, PdfToolType.UNLOCK_PDF) },
            onPasswordChange = onUnlockPasswordChange,
            onOutputNameChange = onUnlockOutputNameChange,
            onRunUnlock = onRunUnlockPdf
          )

          PdfToolType.PROTECT_PDF -> ProtectPdfToolBody(
            state = state,
            libraryDocuments = libraryDocuments,
            onPickPdfFromDevice = { onPickPdfFromDevice(PdfToolType.PROTECT_PDF) },
            onPickPdfFromLibrary = { doc -> onPickPdfFromLibrary(doc, PdfToolType.PROTECT_PDF) },
            onPasswordChange = onProtectPasswordChange,
            onConfirmPasswordChange = onProtectConfirmPasswordChange,
            onDisallowCopyPrintChange = onProtectDisallowCopyPrintChange,
            onOutputNameChange = onProtectOutputNameChange,
            onRunProtect = onRunProtectPdf
          )

          PdfToolType.WATERMARK_PDF -> WatermarkPdfToolBody(
            state = state,
            libraryDocuments = libraryDocuments,
            onPickPdfFromDevice = { onPickPdfFromDevice(PdfToolType.WATERMARK_PDF) },
            onPickPdfFromLibrary = { doc -> onPickPdfFromLibrary(doc, PdfToolType.WATERMARK_PDF) },
            onModeChange = onWatermarkModeChange,
            onTextChange = onWatermarkTextChange,
            onColorChange = onWatermarkColorChange,
            onBoldChange = onWatermarkBoldChange,
            onPickImage = onPickWatermarkImage,
            onOpacityChange = onWatermarkOpacityChange,
            onScaleChange = onWatermarkScaleChange,
            onRotationChange = onWatermarkRotationChange,
            onPositionChange = onWatermarkPositionChange,
            onPageRangeChange = onWatermarkPageRangeChange,
            onOutputNameChange = onWatermarkOutputNameChange,
            onRunApplyWatermark = onRunApplyWatermark
          )

          PdfToolType.ORGANIZE_PDF -> OrganizePdfToolBody(
            state = state,
            libraryDocuments = libraryDocuments,
            onPickPdfFromDevice = { onPickPdfFromDevice(PdfToolType.ORGANIZE_PDF) },
            onPickPdfFromLibrary = { doc -> onPickPdfFromLibrary(doc, PdfToolType.ORGANIZE_PDF) },
            onRotatePage = onRotateOrganizePage,
            onRotateAll = onRotateAllOrganizePages,
            onMovePage = onMoveOrganizePage,
            onToggleRemove = onToggleRemoveOrganizePage,
            onReset = onResetOrganizePages,
            onOutputNameChange = onOrganizeOutputNameChange,
            onRunOrganize = onRunOrganizePdf
          )
        }

        Spacer(Modifier.height(24.dp))
      }
    }
  }
}

@Composable
private fun EncryptedPdfPromptBanner(onSwitchToUnlock: () -> Unit) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(
        imageVector = Icons.Outlined.LockOpen,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.tertiary
      )
      Text(
        text = stringResource(R.string.tool_unlock_prompt_switch),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.weight(1f)
      )
      Button(
        onClick = onSwitchToUnlock,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("tool_unlock_switch_btn")
      ) {
        Text(stringResource(R.string.tool_unlock_switch_btn), maxLines = 1, softWrap = false)
      }
    }
  }
}

@Composable
private fun ImageToPdfToolBody(
  state: PdfToolsUiState,
  onPickImages: () -> Unit,
  onRemoveAt: (Int) -> Unit,
  onMoveAt: (Int, Int) -> Unit,
  onOutputNameChange: (String) -> Unit,
  onPageSizeModeChange: (PdfPageSizeMode) -> Unit,
  onCreatePdf: () -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Button(
      onClick = onPickImages,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .testTag("tool_select_images_button")
    ) {
      Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text(stringResource(R.string.tool_pick_images_btn))
    }

    if (state.selectedImages.isNotEmpty()) {
      Text(
        text = stringResource(R.string.tool_selected_images_count, state.selectedImages.size),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
      )

      state.selectedImages.forEachIndexed { idx, img ->
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "${idx + 1}. ${img.displayName}",
              style = MaterialTheme.typography.bodyMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            IconButton(
              onClick = { onMoveAt(idx, -1) },
              enabled = idx > 0,
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            IconButton(
              onClick = { onMoveAt(idx, 1) },
              enabled = idx < state.selectedImages.lastIndex,
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            IconButton(
              onClick = { onRemoveAt(idx) },
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          selected = state.imagePageSizeMode == PdfPageSizeMode.A4_AUTO_FIT,
          onClick = { onPageSizeModeChange(PdfPageSizeMode.A4_AUTO_FIT) },
          label = { Text(stringResource(R.string.tool_page_size_a4), maxLines = 1, softWrap = false) }
        )
        FilterChip(
          selected = state.imagePageSizeMode == PdfPageSizeMode.MATCH_IMAGE,
          onClick = { onPageSizeModeChange(PdfPageSizeMode.MATCH_IMAGE) },
          label = { Text(stringResource(R.string.tool_page_size_match), maxLines = 1, softWrap = false) }
        )
      }

      OutlinedTextField(
        value = state.imageOutputName,
        onValueChange = onOutputNameChange,
        label = { Text(stringResource(R.string.tool_output_name_label)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      )

      Button(
        onClick = onCreatePdf,
        enabled = !state.isProcessing,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("tool_create_pdf_button")
      ) {
        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.tool_create_pdf_btn))
      }
    }
  }
}

@Composable
private fun SplitPdfToolBody(
  state: PdfToolsUiState,
  libraryDocuments: List<DocumentDescriptor>,
  onPickPdfFromDevice: () -> Unit,
  onPickPdfFromLibrary: (DocumentDescriptor) -> Unit,
  onSplitModeChange: (SplitModeType) -> Unit,
  onSplitRangeChange: (String) -> Unit,
  onSplitChunkSizeChange: (Int) -> Unit,
  onSplitOutputNameChange: (String) -> Unit,
  onRunSplit: () -> Unit
) {
  val totalPages = state.inspection?.pageCount ?: 1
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
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        FilterChip(
          selected = state.splitMode == SplitModeType.PAGE_RANGE,
          onClick = { onSplitModeChange(SplitModeType.PAGE_RANGE) },
          label = { Text(stringResource(R.string.tool_split_mode_range), maxLines = 1, softWrap = false) }
        )
        FilterChip(
          selected = state.splitMode == SplitModeType.EVERY_PAGE,
          onClick = { onSplitModeChange(SplitModeType.EVERY_PAGE) },
          label = { Text(stringResource(R.string.tool_split_mode_every), maxLines = 1, softWrap = false) }
        )
        FilterChip(
          selected = state.splitMode == SplitModeType.FIXED_CHUNKS,
          onClick = { onSplitModeChange(SplitModeType.FIXED_CHUNKS) },
          label = { Text(stringResource(R.string.tool_split_mode_chunks), maxLines = 1, softWrap = false) }
        )
      }

      when (state.splitMode) {
        SplitModeType.PAGE_RANGE -> {
          OutlinedTextField(
            value = state.splitRangeSpec,
            onValueChange = onSplitRangeChange,
            label = { Text(stringResource(R.string.tool_split_range_hint, totalPages)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("tool_split_range_input")
          )
        }

        SplitModeType.FIXED_CHUNKS -> {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = stringResource(R.string.tool_split_chunk_label, state.splitChunkSize),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
              OutlinedButton(
                onClick = { onSplitChunkSizeChange(state.splitChunkSize - 1) },
                enabled = state.splitChunkSize > 1,
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Outlined.Remove, contentDescription = null)
              }
              Spacer(Modifier.width(8.dp))
              OutlinedButton(
                onClick = { onSplitChunkSizeChange(state.splitChunkSize + 1) },
                enabled = state.splitChunkSize < totalPages,
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
              }
            }
          }
        }

        SplitModeType.EVERY_PAGE -> Unit
      }

      OutlinedTextField(
        value = state.splitOutputName,
        onValueChange = onSplitOutputNameChange,
        label = { Text(stringResource(R.string.tool_output_name_label)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      )

      Button(
        onClick = onRunSplit,
        enabled = !state.isProcessing,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("tool_run_split_button")
      ) {
        Text(stringResource(R.string.tool_split_action_btn))
      }
    }
  }
}

@Composable
private fun CleanPdfToolBody(
  state: PdfToolsUiState,
  libraryDocuments: List<DocumentDescriptor>,
  onPickPdfFromDevice: () -> Unit,
  onPickPdfFromLibrary: (DocumentDescriptor) -> Unit,
  onToggleEmbeddedImage: (String) -> Unit,
  onTogglePageRemoval: (Int) -> Unit,
  onRunClean: () -> Unit
) {
  var subTab by remember { mutableIntStateOf(0) }
  val inspection = state.inspection

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    PdfSourcePickerBlock(
      selectedName = state.sourcePdfName.takeIf { state.sourcePdfFile != null },
      selectedPages = inspection?.pageCount ?: 0,
      libraryDocuments = libraryDocuments,
      onPickFromDevice = onPickPdfFromDevice,
      onPickFromLibrary = onPickPdfFromLibrary
    )

    if (state.sourcePdfFile != null && inspection != null && !inspection.isPasswordProtected) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          selected = subTab == 0,
          onClick = { subTab = 0 },
          label = {
            Text(
              stringResource(R.string.tool_tab_embedded_images, inspection.embeddedImages.size),
              maxLines = 1,
              softWrap = false
            )
          }
        )
        FilterChip(
          selected = subTab == 1,
          onClick = { subTab = 1 },
          label = {
            Text(
              stringResource(R.string.tool_tab_pdf_pages, inspection.pageCount),
              maxLines = 1,
              softWrap = false
            )
          }
        )
      }

      if (subTab == 0) {
        if (inspection.embeddedImages.isEmpty()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = stringResource(R.string.tool_no_embedded_images),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(12.dp)
            )
          }
        } else {
          inspection.embeddedImages.forEach { img ->
            val checked = img.id in state.selectedImagesToDelete
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (checked) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              },
              border = if (checked) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onToggleEmbeddedImage(img.id) }
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                if (img.thumbnail != null) {
                  Image(
                    bitmap = img.thumbnail.asImageBitmap(),
                    contentDescription = img.xObjectName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .size(52.dp)
                      .clip(RoundedCornerShape(8.dp))
                  )
                } else {
                  Icon(
                    Icons.Outlined.HideImage,
                    contentDescription = null,
                    tint = PdfAccent,
                    modifier = Modifier.size(40.dp)
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = img.xObjectName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = stringResource(
                      R.string.tool_image_page_info,
                      img.pageNumber,
                      img.widthPx,
                      img.heightPx
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Checkbox(
                  checked = checked,
                  onCheckedChange = { onToggleEmbeddedImage(img.id) }
                )
              }
            }
          }
        }
      } else {
        inspection.pages.forEach { page ->
          val checked = page.pageNumber in state.selectedPagesToDelete
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (checked) {
              MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            } else {
              MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
            border = if (checked) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { onTogglePageRemoval(page.pageNumber) }
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              if (page.thumbnail != null) {
                Image(
                  bitmap = page.thumbnail.asImageBitmap(),
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .size(width = 44.dp, height = 58.dp)
                    .clip(RoundedCornerShape(6.dp))
                )
              } else {
                Icon(
                  Icons.Outlined.PictureAsPdf,
                  contentDescription = null,
                  tint = PdfAccent,
                  modifier = Modifier.size(34.dp)
                )
              }
              Text(
                text = stringResource(R.string.tool_page_label, page.pageNumber),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
              )
              Checkbox(
                checked = checked,
                onCheckedChange = { onTogglePageRemoval(page.pageNumber) }
              )
            }
          }
        }
      }

      val totalSelected = state.selectedImagesToDelete.size + state.selectedPagesToDelete.size
      Button(
        onClick = onRunClean,
        enabled = totalSelected > 0 && !state.isProcessing,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("tool_run_clean_button")
      ) {
        Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.tool_delete_selected_btn, totalSelected))
      }
    }
  }
}

@Composable
private fun CompressPdfToolBody(
  state: PdfToolsUiState,
  libraryDocuments: List<DocumentDescriptor>,
  onPickPdfFromDevice: () -> Unit,
  onPickPdfFromLibrary: (DocumentDescriptor) -> Unit,
  onCompressionLevelChange: (CompressionLevel) -> Unit,
  onRunCompress: () -> Unit
) {
  val context = LocalContext.current
  val lang = LocalAppLanguage.current
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    PdfSourcePickerBlock(
      selectedName = state.sourcePdfName.takeIf { state.sourcePdfFile != null },
      selectedPages = state.inspection?.pageCount ?: 0,
      libraryDocuments = libraryDocuments,
      onPickFromDevice = onPickPdfFromDevice,
      onPickFromLibrary = onPickPdfFromLibrary
    )

    val srcFile = state.sourcePdfFile
    if (srcFile != null && state.inspection?.isPasswordProtected != true) {
      val origSizeText = remember(srcFile.length(), lang) {
        Formatter.formatShortFileSize(context, srcFile.length())
      }
      Text(
        text = "${state.sourcePdfName} ($origSizeText)",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      val levels = listOf(
        CompressionLevel.LIGHT to R.string.tool_compress_light,
        CompressionLevel.MEDIUM to R.string.tool_compress_medium,
        CompressionLevel.HIGH to R.string.tool_compress_high
      )
      levels.forEach { (level, titleRes) ->
        val selected = state.compressionLevel == level
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
          } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
          },
          border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCompressionLevelChange(level) }
            .minimumInteractiveComponentSize()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = stringResource(titleRes),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
            if (selected) {
              Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }

      Button(
        onClick = onRunCompress,
        enabled = !state.isProcessing,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("tool_run_compress_button")
      ) {
        Text(stringResource(R.string.tool_compress_action_btn))
      }
    }
  }
}

@Composable
private fun MergePdfToolBody(
  state: PdfToolsUiState,
  libraryDocuments: List<DocumentDescriptor>,
  onAddMergePdfs: () -> Unit,
  onAddAllLibraryPdfs: () -> Unit,
  onClearAll: () -> Unit,
  onPickPdfFromLibrary: (DocumentDescriptor) -> Unit,
  onRemoveAt: (Int) -> Unit,
  onMoveAt: (Int, Int) -> Unit,
  onOutputNameChange: (String) -> Unit,
  onRunMerge: () -> Unit
) {
  val pdfs = remember(libraryDocuments) {
    libraryDocuments.filter { it.format == DocumentFormat.PDF }
  }
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Button(
      onClick = onAddMergePdfs,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .testTag("tool_add_merge_pdf_button")
    ) {
      Icon(Icons.Outlined.Add, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text(stringResource(R.string.tool_merge_add_pdf))
    }

    if (state.mergeItems.isNotEmpty() || pdfs.size >= 2) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        if (state.mergeItems.isNotEmpty()) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer
          ) {
            Text(
              text = stringResource(R.string.tool_merge_count_badge, state.mergeItems.size),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("tool_merge_count_badge")
            )
          }
        } else {
          Spacer(Modifier.width(4.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (pdfs.size >= 2) {
            OutlinedButton(
              onClick = onAddAllLibraryPdfs,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Text(
                text = stringResource(R.string.tool_merge_add_all_library),
                maxLines = 1,
                softWrap = false
              )
            }
          }
          if (state.mergeItems.isNotEmpty()) {
            OutlinedButton(
              onClick = onClearAll,
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(Icons.Outlined.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(stringResource(R.string.tool_merge_clear_all), maxLines = 1, softWrap = false)
            }
          }
        }
      }
    }

    if (pdfs.isNotEmpty()) {
      Text(
        text = stringResource(R.string.tool_pick_pdf_library),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 180.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        pdfs.forEach { doc ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .clickable { onPickPdfFromLibrary(doc) }
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = PdfAccent, modifier = Modifier.size(18.dp))
              Text(
                doc.displayName,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }

    state.mergeItems.forEachIndexed { idx, (_, name) ->
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "${idx + 1}. $name",
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
          IconButton(onClick = { onMoveAt(idx, -1) }, enabled = idx > 0) {
            Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
          }
          IconButton(onClick = { onMoveAt(idx, 1) }, enabled = idx < state.mergeItems.lastIndex) {
            Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
          }
          IconButton(onClick = { onRemoveAt(idx) }) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
          }
        }
      }
    }

    if (state.mergeItems.size >= 2) {
      OutlinedTextField(
        value = state.mergeOutputName,
        onValueChange = onOutputNameChange,
        label = { Text(stringResource(R.string.tool_output_name_label)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      )
      Button(
        onClick = onRunMerge,
        enabled = !state.isProcessing,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("tool_run_merge_button")
      ) {
        Text(stringResource(R.string.tool_merge_action_btn, state.mergeItems.size))
      }
    }
  }
}

@Composable
internal fun PdfSourcePickerBlock(
  selectedName: String?,
  selectedPages: Int,
  libraryDocuments: List<DocumentDescriptor>,
  onPickFromDevice: () -> Unit,
  onPickFromLibrary: (DocumentDescriptor) -> Unit
) {
  val pdfs = remember(libraryDocuments) {
    libraryDocuments.filter { it.format == DocumentFormat.PDF }.take(8)
  }

  if (selectedName != null) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = PdfAccent)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = selectedName,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          if (selectedPages > 0) {
            Text(
              text = stringResource(R.string.tool_tab_pdf_pages, selectedPages),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        OutlinedButton(
          onClick = onPickFromDevice,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.minimumInteractiveComponentSize()
        ) {
          Text(stringResource(R.string.tool_change_pdf), maxLines = 1, softWrap = false)
        }
      }
    }
    HorizontalDivider()
  } else {
    Button(
      onClick = onPickFromDevice,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .testTag("tool_pick_pdf_device_button")
    ) {
      Icon(Icons.Outlined.FileOpen, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text(stringResource(R.string.tool_pick_pdf_device))
    }

    if (pdfs.isNotEmpty()) {
      Text(
        text = stringResource(R.string.tool_pick_pdf_library),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      pdfs.forEach { doc ->
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onPickFromLibrary(doc) }
            .minimumInteractiveComponentSize()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = PdfAccent, modifier = Modifier.size(20.dp))
            Text(
              text = doc.displayName,
              style = MaterialTheme.typography.bodyMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PdfOperationCompletedCard(
  completed: PdfToolCompletedState,
  onOpenDocument: (DocumentDescriptor) -> Unit,
  onSaveCopy: (DocumentDescriptor) -> Unit
) {
  val context = LocalContext.current
  val lang = LocalAppLanguage.current
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = SupportFullGreen.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, SupportFullGreen.copy(alpha = 0.45f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("tool_result_card")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = SupportFullGreen)
        Text(
          text = stringResource(R.string.tool_result_success, completed.outputDescriptors.size),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = SupportFullGreen
        )
      }

      if (completed.originalBytes > 0L && completed.outputBytes > 0L) {
        val origText = remember(completed.originalBytes, lang) {
          Formatter.formatShortFileSize(context, completed.originalBytes)
        }
        val outText = remember(completed.outputBytes, lang) {
          Formatter.formatShortFileSize(context, completed.outputBytes)
        }
        val savedPct = if (completed.outputBytes < completed.originalBytes) {
          (((completed.originalBytes - completed.outputBytes) * 100L) / completed.originalBytes).toInt()
        } else {
          0
        }
        Text(
          text = stringResource(R.string.tool_result_size_saved, origText, outText, savedPct),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      completed.outputDescriptors.forEach { doc ->
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surface,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = doc.displayName,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            OutlinedButton(
              onClick = { onSaveCopy(doc) },
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(stringResource(R.string.tool_save_copy_output), maxLines = 1, softWrap = false)
            }
            Button(
              onClick = { onOpenDocument(doc) },
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Text(stringResource(R.string.tool_open_output), maxLines = 1, softWrap = false)
            }
          }
        }
      }
    }
  }
}
