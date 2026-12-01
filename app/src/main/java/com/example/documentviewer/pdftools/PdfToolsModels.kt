package com.example.documentviewer.pdftools

import android.graphics.Bitmap
import android.net.Uri
import java.io.File

enum class PdfToolType {
  IMAGE_TO_PDF,
  SPLIT_PDF,
  CLEAN_IMAGES_PAGES,
  COMPRESS_PDF,
  MERGE_PDF,
  UNLOCK_PDF,
  PROTECT_PDF,
  WATERMARK_PDF,
  ORGANIZE_PDF
}

enum class PdfPageSizeMode {
  A4_AUTO_FIT,
  MATCH_IMAGE
}

enum class SplitModeType {
  PAGE_RANGE,
  EVERY_PAGE,
  FIXED_CHUNKS
}

enum class CompressionLevel(
  val jpegQuality: Float,
  val maxDimensionPx: Int,
  val renderScale: Float
) {
  LIGHT(jpegQuality = 0.82f, maxDimensionPx = 2100, renderScale = 1.6f),
  MEDIUM(jpegQuality = 0.56f, maxDimensionPx = 1450, renderScale = 1.25f),
  HIGH(jpegQuality = 0.34f, maxDimensionPx = 960, renderScale = 0.95f)
}

enum class WatermarkMode {
  TEXT,
  IMAGE
}

enum class WatermarkPosition {
  CENTER,
  TILED,
  BOTTOM_CORNER
}

data class OrganizePageItem(
  val originalPageNumber: Int,
  val rotationDeg: Int = 0,
  val isRemoved: Boolean = false,
  val thumbnail: Bitmap? = null
)

data class SelectedImageItem(
  val uri: Uri,
  val displayName: String
)

data class PdfEmbeddedImageItem(
  val id: String,
  val pageNumber: Int,
  val xObjectName: String,
  val widthPx: Int,
  val heightPx: Int,
  val thumbnail: Bitmap?
)

data class PdfPagePreviewItem(
  val pageNumber: Int,
  val thumbnail: Bitmap?
)

data class PdfInspectionResult(
  val pageCount: Int,
  val pages: List<PdfPagePreviewItem>,
  val embeddedImages: List<PdfEmbeddedImageItem>,
  val isPasswordProtected: Boolean = false
)

data class PdfOperationOutput(
  val toolType: PdfToolType,
  val files: List<File>,
  val originalBytes: Long = 0L,
  val outputBytes: Long = 0L,
  val removedCount: Int = 0
)
