package com.example.documentviewer.pdftools

import android.app.Application
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.documentviewer.data.DocumentRepository
import com.example.documentviewer.model.DocumentDescriptor
import com.example.documentviewer.model.DocumentFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PdfToolCompletedState(
  val toolType: PdfToolType,
  val outputDescriptors: List<DocumentDescriptor>,
  val originalBytes: Long,
  val outputBytes: Long,
  val removedCount: Int = 0
)

data class PdfToolsUiState(
  val activeTool: PdfToolType? = null,
  val selectedImages: List<SelectedImageItem> = emptyList(),
  val imageOutputName: String = "",
  val imagePageSizeMode: PdfPageSizeMode = PdfPageSizeMode.A4_AUTO_FIT,
  val sourcePdfFile: File? = null,
  val sourcePdfName: String = "",
  val inspection: PdfInspectionResult? = null,
  val isInspecting: Boolean = false,
  val selectedImagesToDelete: Set<String> = emptySet(),
  val selectedPagesToDelete: Set<Int> = emptySet(),
  val splitMode: SplitModeType = SplitModeType.PAGE_RANGE,
  val splitRangeSpec: String = "1",
  val splitChunkSize: Int = 2,
  val splitOutputName: String = "",
  val compressionLevel: CompressionLevel = CompressionLevel.MEDIUM,
  val mergeItems: List<Pair<File, String>> = emptyList(),
  val mergeOutputName: String = "",
  val unlockPassword: String = "",
  val unlockOutputName: String = "",
  val protectPassword: String = "",
  val protectConfirmPassword: String = "",
  val protectDisallowCopyPrint: Boolean = false,
  val protectOutputName: String = "",
  val watermarkMode: WatermarkMode = WatermarkMode.TEXT,
  val watermarkText: String = "",
  val watermarkTextColorInt: Int = Color.parseColor("#B91C1C"),
  val watermarkBold: Boolean = true,
  val watermarkImageUri: Uri? = null,
  val watermarkImageName: String = "",
  val watermarkOpacity: Float = 0.35f,
  val watermarkScaleFraction: Float = 0.55f,
  val watermarkRotationDeg: Int = -35,
  val watermarkPosition: WatermarkPosition = WatermarkPosition.CENTER,
  val watermarkPageRange: String = "",
  val watermarkOutputName: String = "",
  val organizePages: List<OrganizePageItem> = emptyList(),
  val organizeOutputName: String = "",
  val isProcessing: Boolean = false,
  val completedResult: PdfToolCompletedState? = null,
  val errorMessage: String? = null
)

class PdfToolsViewModel(application: Application) : AndroidViewModel(application) {
  private val engine = PdfToolsEngine(application)
  private val repository = DocumentRepository(application)

  private val _uiState = MutableStateFlow(PdfToolsUiState())
  val uiState: StateFlow<PdfToolsUiState> = _uiState.asStateFlow()

  fun openTool(tool: PdfToolType) {
    _uiState.update { state ->
      val rebuiltOrganize = if (tool == PdfToolType.ORGANIZE_PDF && state.organizePages.isEmpty()) {
        state.inspection?.pages?.map {
          OrganizePageItem(originalPageNumber = it.pageNumber, thumbnail = it.thumbnail)
        }.orEmpty()
      } else {
        state.organizePages
      }
      state.copy(
        activeTool = tool,
        organizePages = rebuiltOrganize,
        errorMessage = null,
        completedResult = null,
        selectedImagesToDelete = emptySet(),
        selectedPagesToDelete = emptySet()
      )
    }
  }

  fun closeTool() {
    _uiState.update {
      it.copy(
        activeTool = null,
        errorMessage = null
      )
    }
  }

  fun switchToUnlockCurrentPdf() {
    _uiState.update { state ->
      val cleanStem = cleanDisplayStem(state.sourcePdfName, "PDF")
      state.copy(
        activeTool = PdfToolType.UNLOCK_PDF,
        unlockPassword = "",
        unlockOutputName = "${cleanStem}_unlocked",
        errorMessage = null,
        completedResult = null
      )
    }
  }

  fun clearCompletedResult() {
    _uiState.update { it.copy(completedResult = null) }
  }

  fun clearError() {
    _uiState.update { it.copy(errorMessage = null) }
  }

  // --- Image to PDF ---
  fun addImageUris(uris: List<Uri>) {
    if (uris.isEmpty()) return
    val newItems = uris.map { uri ->
      SelectedImageItem(uri = uri, displayName = engine.queryDisplayName(uri))
    }
    _uiState.update { state ->
      val combined = (state.selectedImages + newItems).distinctBy { it.uri.toString() }
      val defaultName = state.imageOutputName.ifBlank {
        cleanDisplayStem(newItems.firstOrNull()?.displayName.orEmpty(), "Images")
      }
      state.copy(
        activeTool = PdfToolType.IMAGE_TO_PDF,
        selectedImages = combined,
        imageOutputName = defaultName,
        completedResult = null,
        errorMessage = null
      )
    }
  }

  fun removeSelectedImage(index: Int) {
    _uiState.update { state ->
      if (index !in state.selectedImages.indices) return@update state
      val mutable = state.selectedImages.toMutableList()
      mutable.removeAt(index)
      state.copy(selectedImages = mutable)
    }
  }

  fun moveSelectedImage(index: Int, delta: Int) {
    _uiState.update { state ->
      val target = index + delta
      if (index !in state.selectedImages.indices || target !in state.selectedImages.indices) {
        return@update state
      }
      val mutable = state.selectedImages.toMutableList()
      val item = mutable.removeAt(index)
      mutable.add(target, item)
      state.copy(selectedImages = mutable)
    }
  }

  fun updateImageOutputName(name: String) {
    _uiState.update { it.copy(imageOutputName = name) }
  }

  fun updateImagePageSizeMode(mode: PdfPageSizeMode) {
    _uiState.update { it.copy(imagePageSizeMode = mode) }
  }

  fun runImagesToPdf(onLibraryChanged: () -> Unit = {}) {
    val snapshot = _uiState.value
    if (snapshot.selectedImages.isEmpty() || snapshot.isProcessing) return
    viewModelScope.launch {
      _uiState.update { it.copy(isProcessing = true, errorMessage = null, completedResult = null) }
      val result = engine.createPdfFromImages(
        images = snapshot.selectedImages,
        outputBaseName = snapshot.imageOutputName,
        pageSizeMode = snapshot.imagePageSizeMode
      )
      handleOperationResult(result, onLibraryChanged)
    }
  }

  // --- Shared PDF Source Selection (from Library or System Picker) ---
  fun selectPdfFromLibrary(descriptor: DocumentDescriptor, toolType: PdfToolType) {
    viewModelScope.launch {
      _uiState.update { it.copy(isInspecting = true, errorMessage = null, completedResult = null) }
      val prepared = repository.prepareDescriptorForOpen(descriptor)
      prepared.onSuccess { valid ->
        val file = resolveReadableFile(valid)
        if (file == null) {
          _uiState.update {
            it.copy(isInspecting = false, errorMessage = "Unable to access selected PDF")
          }
          return@launch
        }
        applySourcePdfFile(file, valid.displayName, toolType)
      }.onFailure { err ->
        _uiState.update { it.copy(isInspecting = false, errorMessage = err.message) }
      }
    }
  }

  fun selectPdfFromUri(uri: Uri, toolType: PdfToolType) {
    viewModelScope.launch {
      _uiState.update { it.copy(isInspecting = true, errorMessage = null, completedResult = null) }
      val copiedRes = engine.copyUriToTempPdf(uri)
      copiedRes.onSuccess { file ->
        val display = resolveHumanDisplayName(uri, engine.queryDisplayName(uri))
        applySourcePdfFile(file, display, toolType)
      }.onFailure { err ->
        _uiState.update { it.copy(isInspecting = false, errorMessage = err.message) }
      }
    }
  }

  private suspend fun applySourcePdfFile(file: File, displayName: String, toolType: PdfToolType) {
    val cleanDisplay = normalizePdfDisplayName(displayName)
    val cleanStem = cleanDisplayStem(cleanDisplay, "Document")
    if (toolType == PdfToolType.MERGE_PDF) {
      _uiState.update { state ->
        val updated = (state.mergeItems + (file to cleanDisplay)).distinctBy { it.first.absolutePath }
        state.copy(
          activeTool = PdfToolType.MERGE_PDF,
          mergeItems = updated,
          mergeOutputName = state.mergeOutputName.ifBlank { "${cleanStem}_merged" },
          isInspecting = false
        )
      }
      return
    }

    val inspection = engine.inspectPdf(file).getOrNull()
    val total = inspection?.pageCount ?: 1
    val orgItems = inspection?.pages?.map {
      OrganizePageItem(originalPageNumber = it.pageNumber, thumbnail = it.thumbnail)
    }.orEmpty()
    _uiState.update { state ->
      state.copy(
        activeTool = toolType,
        sourcePdfFile = file,
        sourcePdfName = cleanDisplay,
        inspection = inspection,
        isInspecting = false,
        selectedImagesToDelete = emptySet(),
        selectedPagesToDelete = emptySet(),
        splitRangeSpec = if (total > 1) "1-$total" else "1",
        splitOutputName = cleanStem,
        unlockPassword = "",
        unlockOutputName = "${cleanStem}_unlocked",
        protectPassword = "",
        protectConfirmPassword = "",
        protectOutputName = "${cleanStem}_protected",
        watermarkOutputName = "${cleanStem}_watermarked",
        watermarkPageRange = "",
        organizePages = orgItems,
        organizeOutputName = "${cleanStem}_organized"
      )
    }
  }

  // --- Split PDF ---
  fun updateSplitMode(mode: SplitModeType) {
    _uiState.update { it.copy(splitMode = mode) }
  }

  fun updateSplitRangeSpec(spec: String) {
    _uiState.update { it.copy(splitRangeSpec = spec) }
  }

  fun updateSplitChunkSize(size: Int) {
    _uiState.update { it.copy(splitChunkSize = size.coerceIn(1, 50)) }
  }

  fun updateSplitOutputName(name: String) {
    _uiState.update { it.copy(splitOutputName = name) }
  }

  fun runSplitPdf(onLibraryChanged: () -> Unit = {}) {
    val state = _uiState.value
    val src = state.sourcePdfFile ?: return
    if (state.isProcessing) return
    val baseName = state.splitOutputName.ifBlank { cleanDisplayStem(state.sourcePdfName, "Split") }
    viewModelScope.launch {
      _uiState.update { it.copy(isProcessing = true, errorMessage = null, completedResult = null) }
      val res = engine.splitPdf(
        sourcePdf = src,
        mode = state.splitMode,
        rangeSpec = state.splitRangeSpec,
        chunkSize = state.splitChunkSize,
        outputBaseName = baseName
      )
      handleOperationResult(res, onLibraryChanged)
    }
  }

  // --- Remove Embedded Images & Pages from PDF ---
  fun toggleEmbeddedImageSelection(imageId: String) {
    _uiState.update { state ->
      val next = state.selectedImagesToDelete.toMutableSet()
      if (!next.add(imageId)) next.remove(imageId)
      state.copy(selectedImagesToDelete = next)
    }
  }

  fun togglePageRemovalSelection(pageNumber: Int) {
    _uiState.update { state ->
      val next = state.selectedPagesToDelete.toMutableSet()
      if (!next.add(pageNumber)) next.remove(pageNumber)
      state.copy(selectedPagesToDelete = next)
    }
  }

  fun runCleanImagesAndPages(onLibraryChanged: () -> Unit = {}) {
    val state = _uiState.value
    val src = state.sourcePdfFile ?: return
    val inspection = state.inspection ?: return
    if (state.isProcessing) return

    val imgsToRemove = inspection.embeddedImages.filter { it.id in state.selectedImagesToDelete }
    val pagesToRemove = state.selectedPagesToDelete
    if (imgsToRemove.isEmpty() && pagesToRemove.isEmpty()) return

    val outName = "${cleanDisplayStem(state.sourcePdfName, "Document")}_cleaned"
    viewModelScope.launch {
      _uiState.update { it.copy(isProcessing = true, errorMessage = null, completedResult = null) }
      val res = engine.removeEmbeddedImagesAndPages(
        sourcePdf = src,
        imagesToRemove = imgsToRemove,
        pagesToRemove = pagesToRemove,
        outputFileName = outName
      )
      handleOperationResult(res, onLibraryChanged)
    }
  }

  // --- Compress PDF ---
  fun updateCompressionLevel(level: CompressionLevel) {
    _uiState.update { it.copy(compressionLevel = level) }
  }

  fun runCompressPdf(onLibraryChanged: () -> Unit = {}) {
    val state = _uiState.value
    val src = state.sourcePdfFile ?: return
    if (state.isProcessing) return
    val outName = "${cleanDisplayStem(state.sourcePdfName, "Document")}_compressed"
    viewModelScope.launch {
      _uiState.update { it.copy(isProcessing = true, errorMessage = null, completedResult = null) }
      val res = engine.compressPdf(
        sourcePdf = src,
        level = state.compressionLevel,
        outputFileName = outName
      )
      handleOperationResult(res, onLibraryChanged)
    }
  }

  // --- Merge PDFs (supports 10+ batch selection seamlessly) ---
  fun addMergePdfUris(uris: List<Uri>) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      _uiState.update { it.copy(isInspecting = true, errorMessage = null, completedResult = null) }
      val added = mutableListOf<Pair<File, String>>()
      for (uri in uris) {
        engine.copyUriToTempPdf(uri, "merge").onSuccess { file ->
          val display = normalizePdfDisplayName(
            resolveHumanDisplayName(uri, engine.queryDisplayName(uri))
          )
          added.add(file to display)
        }
      }
      _uiState.update { state ->
        val merged = (state.mergeItems + added).distinctBy { it.first.absolutePath }
        val firstStem = merged.firstOrNull()?.second?.let { cleanDisplayStem(it, "Merged") } ?: "Merged"
        state.copy(
          activeTool = PdfToolType.MERGE_PDF,
          mergeItems = merged,
          mergeOutputName = state.mergeOutputName.ifBlank { "${firstStem}_merged" },
          isInspecting = false
        )
      }
    }
  }

  fun addAllLibraryPdfsToMerge(libraryDocuments: List<DocumentDescriptor>) {
    val pdfs = libraryDocuments.filter { it.format == DocumentFormat.PDF }
    if (pdfs.isEmpty()) return
    viewModelScope.launch {
      _uiState.update { it.copy(isInspecting = true, errorMessage = null, completedResult = null) }
      val added = mutableListOf<Pair<File, String>>()
      for (doc in pdfs) {
        repository.prepareDescriptorForOpen(doc).onSuccess { valid ->
          val file = resolveReadableFile(valid)
          if (file != null) {
            added.add(file to normalizePdfDisplayName(valid.displayName))
          }
        }
      }
      _uiState.update { state ->
        val combined = (state.mergeItems + added).distinctBy { it.first.absolutePath }
        val firstStem = combined.firstOrNull()?.second?.let { cleanDisplayStem(it, "Merged") } ?: "Merged"
        state.copy(
          activeTool = PdfToolType.MERGE_PDF,
          mergeItems = combined,
          mergeOutputName = state.mergeOutputName.ifBlank { "${firstStem}_merged" },
          isInspecting = false
        )
      }
    }
  }

  fun clearMergeItems() {
    _uiState.update { it.copy(mergeItems = emptyList(), completedResult = null, errorMessage = null) }
  }

  fun removeMergeItem(index: Int) {
    _uiState.update { state ->
      if (index !in state.mergeItems.indices) return@update state
      val list = state.mergeItems.toMutableList()
      list.removeAt(index)
      state.copy(mergeItems = list)
    }
  }

  fun moveMergeItem(index: Int, delta: Int) {
    _uiState.update { state ->
      val target = index + delta
      if (index !in state.mergeItems.indices || target !in state.mergeItems.indices) {
        return@update state
      }
      val list = state.mergeItems.toMutableList()
      val item = list.removeAt(index)
      list.add(target, item)
      state.copy(mergeItems = list)
    }
  }

  fun updateMergeOutputName(name: String) {
    _uiState.update { it.copy(mergeOutputName = name) }
  }

  fun runMergePdfs(onLibraryChanged: () -> Unit = {}) {
    val state = _uiState.value
    if (state.mergeItems.size < 2 || state.isProcessing) return
    val outName = state.mergeOutputName.ifBlank {
      "${cleanDisplayStem(state.mergeItems.first().second, "Merged")}_merged"
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isProcessing = true, errorMessage = null, completedResult = null) }
      val res = engine.mergePdfs(
        sourcePdfs = state.mergeItems.map { it.first },
        outputFileName = outName
      )
      handleOperationResult(res, onLibraryChanged)
    }
  }

  // --- Unlock PDF ---
  fun updateUnlockPassword(password: String) {
    _uiState.update { it.copy(unlockPassword = password, errorMessage = null) }
  }

  fun updateUnlockOutputName(name: String) {
    _uiState.update { it.copy(unlockOutputName = name) }
  }

  fun runUnlockPdf(onLibraryChanged: () -> Unit = {}) {
    val state = _uiState.value
    val src = state.sourcePdfFile ?: return
    if (state.isProcessing) return
    val outName = state.unlockOutputName.ifBlank {
      "${cleanDisplayStem(state.sourcePdfName, "Document")}_unlocked"
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isProcessing = true, errorMessage = null, completedResult = null) }
      val res = engine.unlockPdf(
        sourcePdf = src,
        password = state.unlockPassword,
        outputFileName = outName
      )
      val mapped = res.recoverCatching { err ->
        if (err.message == "WRONG_PASSWORD") {
          throw IllegalArgumentException(
            getApplication<Application>().getString(R.string.tool_unlock_wrong_password)
          )
        }
        throw err
      }
      handleOperationResult(mapped, onLibraryChanged)
    }
  }

  // --- Protect PDF ---
  fun updateProtectPassword(password: String) {
    _uiState.update { it.copy(protectPassword = password, errorMessage = null) }
  }

  fun updateProtectConfirmPassword(confirm: String) {
    _uiState.update { it.copy(protectConfirmPassword = confirm, errorMessage = null) }
  }

  fun updateProtectDisallowCopyPrint(disallow: Boolean) {
    _uiState.update { it.copy(protectDisallowCopyPrint = disallow) }
  }

  fun updateProtectOutputName(name: String) {
    _uiState.update { it.copy(protectOutputName = name) }
  }

  fun runProtectPdf(onLibraryChanged: () -> Unit = {}) {
    val state = _uiState.value
    val src = state.sourcePdfFile ?: return
    if (state.isProcessing) return
    if (state.protectPassword.isBlank() || state.protectPassword != state.protectConfirmPassword) {
      _uiState.update {
        it.copy(errorMessage = getApplication<Application>().getString(R.string.tool_protect_mismatch))
      }
      return
    }
    val outName = state.protectOutputName.ifBlank {
      "${cleanDisplayStem(state.sourcePdfName, "Document")}_protected"
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isProcessing = true, errorMessage = null, completedResult = null) }
      val res = engine.protectPdf(
        sourcePdf = src,
        openPassword = state.protectPassword,
        disallowCopyAndPrint = state.protectDisallowCopyPrint,
        outputFileName = outName
      )
      handleOperationResult(res, onLibraryChanged)
    }
  }

  // --- Watermark PDF (Text & Transparent Image/Logo) ---
  fun updateWatermarkMode(mode: WatermarkMode) {
    _uiState.update { it.copy(watermarkMode = mode, errorMessage = null) }
  }

  fun updateWatermarkText(text: String) {
    _uiState.update { it.copy(watermarkText = text) }
  }

  fun updateWatermarkColor(colorInt: Int) {
    _uiState.update { it.copy(watermarkTextColorInt = colorInt) }
  }

  fun updateWatermarkBold(bold: Boolean) {
    _uiState.update { it.copy(watermarkBold = bold) }
  }

  fun setWatermarkImage(uri: Uri) {
    val name = engine.queryDisplayName(uri)
    _uiState.update {
      it.copy(
        watermarkMode = WatermarkMode.IMAGE,
        watermarkImageUri = uri,
        watermarkImageName = name,
        errorMessage = null
      )
    }
  }

  fun updateWatermarkOpacity(opacity: Float) {
    _uiState.update { it.copy(watermarkOpacity = opacity.coerceIn(0.05f, 1.0f)) }
  }

  fun updateWatermarkScale(scale: Float) {
    _uiState.update { it.copy(watermarkScaleFraction = scale.coerceIn(0.15f, 0.95f)) }
  }

  fun updateWatermarkRotation(degrees: Int) {
    _uiState.update { it.copy(watermarkRotationDeg = degrees.coerceIn(-180, 180)) }
  }

  fun updateWatermarkPosition(position: WatermarkPosition) {
    _uiState.update { it.copy(watermarkPosition = position) }
  }

  fun updateWatermarkPageRange(spec: String) {
    _uiState.update { it.copy(watermarkPageRange = spec) }
  }

  fun updateWatermarkOutputName(name: String) {
    _uiState.update { it.copy(watermarkOutputName = name) }
  }

  fun runApplyWatermark(onLibraryChanged: () -> Unit = {}) {
    val state = _uiState.value
    val src = state.sourcePdfFile ?: return
    if (state.isProcessing) return
    val textToUse = state.watermarkText.ifBlank {
      getApplication<Application>().getString(R.string.tool_watermark_text_default)
    }
    val outName = state.watermarkOutputName.ifBlank {
      "${cleanDisplayStem(state.sourcePdfName, "Document")}_watermarked"
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isProcessing = true, errorMessage = null, completedResult = null) }
      val res = engine.applyWatermark(
        sourcePdf = src,
        mode = state.watermarkMode,
        text = textToUse,
        textColorInt = state.watermarkTextColorInt,
        isBold = state.watermarkBold,
        imageUri = state.watermarkImageUri,
        opacity = state.watermarkOpacity,
        scaleFraction = state.watermarkScaleFraction,
        rotationDeg = state.watermarkRotationDeg,
        position = state.watermarkPosition,
        pageRangeSpec = state.watermarkPageRange,
        outputFileName = outName
      )
      handleOperationResult(res, onLibraryChanged)
    }
  }

  // --- Organize & Rotate Pages ---
  fun rotateOrganizePage(index: Int) {
    _uiState.update { state ->
      if (index !in state.organizePages.indices) return@update state
      val list = state.organizePages.toMutableList()
      val item = list[index]
      list[index] = item.copy(rotationDeg = (item.rotationDeg + 90) % 360)
      state.copy(organizePages = list)
    }
  }

  fun rotateAllOrganizePages() {
    _uiState.update { state ->
      val updated = state.organizePages.map { item ->
        if (item.isRemoved) item else item.copy(rotationDeg = (item.rotationDeg + 90) % 360)
      }
      state.copy(organizePages = updated)
    }
  }

  fun moveOrganizePage(index: Int, delta: Int) {
    _uiState.update { state ->
      val target = index + delta
      if (index !in state.organizePages.indices || target !in state.organizePages.indices) {
        return@update state
      }
      val list = state.organizePages.toMutableList()
      val moved = list.removeAt(index)
      list.add(target, moved)
      state.copy(organizePages = list)
    }
  }

  fun toggleRemoveOrganizePage(index: Int) {
    _uiState.update { state ->
      if (index !in state.organizePages.indices) return@update state
      val list = state.organizePages.toMutableList()
      val item = list[index]
      val remainingAfter = state.organizePages.count { !it.isRemoved } - if (!item.isRemoved) 1 else 0
      if (!item.isRemoved && remainingAfter <= 0) return@update state
      list[index] = item.copy(isRemoved = !item.isRemoved)
      state.copy(organizePages = list)
    }
  }

  fun resetOrganizePages() {
    _uiState.update { state ->
      val reset = state.inspection?.pages?.map {
        OrganizePageItem(originalPageNumber = it.pageNumber, thumbnail = it.thumbnail)
      }.orEmpty()
      state.copy(organizePages = reset)
    }
  }

  fun updateOrganizeOutputName(name: String) {
    _uiState.update { it.copy(organizeOutputName = name) }
  }

  fun runOrganizePdf(onLibraryChanged: () -> Unit = {}) {
    val state = _uiState.value
    val src = state.sourcePdfFile ?: return
    if (state.isProcessing || state.organizePages.none { !it.isRemoved }) return
    val outName = state.organizeOutputName.ifBlank {
      "${cleanDisplayStem(state.sourcePdfName, "Document")}_organized"
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isProcessing = true, errorMessage = null, completedResult = null) }
      val res = engine.organizePdf(
        sourcePdf = src,
        pageItems = state.organizePages,
        outputFileName = outName
      )
      handleOperationResult(res, onLibraryChanged)
    }
  }

  fun saveDescriptorToDeviceUri(
    descriptor: DocumentDescriptor,
    destinationUri: Uri,
    onResult: (Result<Long>) -> Unit
  ) {
    viewModelScope.launch {
      val result = repository.saveDocumentToDestinationUri(descriptor, destinationUri)
      onResult(result)
    }
  }

  private suspend fun handleOperationResult(
    result: Result<PdfOperationOutput>,
    onLibraryChanged: () -> Unit
  ) {
    result.onSuccess { output ->
      val descriptors = mutableListOf<DocumentDescriptor>()
      for (file in output.files) {
        repository.prepareDocumentFromUri(
          uri = Uri.fromFile(file),
          intentFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        ).onSuccess { desc ->
          descriptors.add(desc)
        }
      }
      onLibraryChanged()
      _uiState.update {
        it.copy(
          isProcessing = false,
          completedResult = PdfToolCompletedState(
            toolType = output.toolType,
            outputDescriptors = descriptors,
            originalBytes = output.originalBytes,
            outputBytes = output.outputBytes,
            removedCount = output.removedCount
          )
        )
      }
    }.onFailure { err ->
      _uiState.update {
        it.copy(
          isProcessing = false,
          errorMessage = err.message ?: "Operation failed"
        )
      }
    }
  }

  private suspend fun resolveHumanDisplayName(uri: Uri, rawCandidate: String): String {
    val recents = runCatching { repository.recentDocuments.first() }.getOrDefault(emptyList())
    val uriStr = uri.toString()
    val path = uri.path
    val matched = recents.firstOrNull { desc ->
      desc.uriString == uriStr ||
        (!path.isNullOrBlank() && desc.cachedFilePath == path)
    }
    if (matched != null && matched.displayName.isNotBlank()) {
      return matched.displayName
    }
    val stem = rawCandidate.substringBeforeLast('.')
    if (SHA256_HEX_REGEX.matches(stem)) {
      return "Document.pdf"
    }
    return rawCandidate
  }

  private fun normalizePdfDisplayName(name: String): String {
    val trimmed = name.trim().ifBlank { "Document.pdf" }
    val stem = trimmed.substringBeforeLast('.')
    if (SHA256_HEX_REGEX.matches(stem)) {
      return "Document.pdf"
    }
    return if (trimmed.endsWith(".pdf", ignoreCase = true)) trimmed else "$trimmed.pdf"
  }

  private fun cleanDisplayStem(displayName: String, fallback: String): String {
    val stem = displayName.trim().substringBeforeLast('.').trim()
    if (stem.isBlank() || SHA256_HEX_REGEX.matches(stem)) return fallback
    return stem
  }

  private suspend fun resolveReadableFile(descriptor: DocumentDescriptor): File? =
    withContext(Dispatchers.IO) {
      val direct = descriptor.cachedFilePath?.let { File(it) }
      if (direct != null && direct.exists() && direct.canRead() && direct.length() > 0L) {
        return@withContext direct
      }
      val parsed = runCatching { Uri.parse(descriptor.uriString) }.getOrNull() ?: return@withContext null
      if (parsed.scheme == "file" && parsed.path != null) {
        return@withContext File(parsed.path!!).takeIf { it.exists() && it.canRead() && it.length() > 0L }
      }
      engine.copyUriToTempPdf(parsed).getOrNull()
    }

  private companion object {
    val SHA256_HEX_REGEX = Regex("^[0-9a-fA-F]{16,}$")
  }
}
