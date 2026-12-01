package com.example.documentviewer.pdftools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.exifinterface.media.ExifInterface
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdfparser.PDFStreamParser
import com.tom_roush.pdfbox.pdfwriter.ContentStreamWriter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.common.PDStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class PdfToolsEngine(private val context: Context) {

  private val outputDir: File
    get() = File(context.filesDir, "imported_docs").apply { if (!exists()) mkdirs() }

  private fun ensureInitialized() {
    initPdfBox(context)
  }

  fun queryDisplayName(uri: Uri): String {
    if (uri.scheme == "file" && uri.path != null) {
      return File(uri.path!!).name
    }
    var name: String? = null
    runCatching {
      context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null
      )?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) name = cursor.getString(idx)
        }
      }
    }
    return name?.takeIf { it.isNotBlank() }
      ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
      ?: "image_${System.currentTimeMillis()}"
  }

  suspend fun copyUriToTempPdf(uri: Uri, prefix: String = "pdf_src"): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val dir = File(context.cacheDir, "pdf_tools_tmp").apply { if (!exists()) mkdirs() }
        val rawName = sanitizeFileName(queryDisplayName(uri)).substringBeforeLast('.')
        val outFile = File(dir, "${prefix}_${rawName}_${System.currentTimeMillis()}.pdf")
        val input = if (uri.scheme == "file" && uri.path != null) {
          FileInputStream(File(uri.path!!))
        } else {
          context.contentResolver.openInputStream(uri)
        } ?: throw IllegalStateException("Cannot read selected PDF file")
        input.use { ins ->
          FileOutputStream(outFile).use { fos ->
            ins.copyTo(fos, bufferSize = 32 * 1024)
            fos.flush()
          }
        }
        require(outFile.exists() && outFile.length() > 0L) { "Selected PDF is empty" }
        outFile
      }
    }

  suspend fun createPdfFromImages(
    images: List<SelectedImageItem>,
    outputBaseName: String,
    pageSizeMode: PdfPageSizeMode,
    jpegQuality: Float = 0.88f
  ): Result<PdfOperationOutput> = withContext(Dispatchers.IO) {
    runCatching {
      require(images.isNotEmpty()) { "Select at least one image" }
      ensureInitialized()

      val fileName = ensurePdfExtension(
        sanitizeFileName(outputBaseName.ifBlank { defaultTimestampName("Images") })
      )
      val outFile = uniqueTargetFile(outputDir, fileName)
      var totalSourceBytes = 0L

      val document = PDDocument()
      try {
        for (item in images) {
          totalSourceBytes += queryUriSize(item.uri)
          val bitmap = decodeBitmapRespectingExif(item.uri, maxEdgePx = 2200)
            ?: throw IllegalStateException("Unable to decode image: ${item.displayName}")
          try {
            val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
            val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)
            val pageRect = when (pageSizeMode) {
              PdfPageSizeMode.MATCH_IMAGE -> PDRectangle(bmpW, bmpH)
              PdfPageSizeMode.A4_AUTO_FIT -> {
                if (bmpW > bmpH) {
                  PDRectangle(PDRectangle.A4.height, PDRectangle.A4.width)
                } else {
                  PDRectangle.A4
                }
              }
            }

            val page = PDPage(pageRect)
            document.addPage(page)

            val pdImage = if (bitmap.hasAlpha()) {
              LosslessFactory.createFromImage(document, bitmap)
            } else {
              JPEGFactory.createFromImage(document, bitmap, jpegQuality.coerceIn(0.4f, 0.96f))
            }

            val margin = if (pageSizeMode == PdfPageSizeMode.MATCH_IMAGE) 0f else 24f
            val availW = (pageRect.width - margin * 2f).coerceAtLeast(1f)
            val availH = (pageRect.height - margin * 2f).coerceAtLeast(1f)
            val scale = min(availW / bmpW, availH / bmpH)
            val drawW = bmpW * scale
            val drawH = bmpH * scale
            val x = (pageRect.width - drawW) * 0.5f
            val y = (pageRect.height - drawH) * 0.5f

            PDPageContentStream(document, page).use { stream ->
              stream.drawImage(pdImage, x, y, drawW, drawH)
            }
          } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
          }
        }
        document.save(outFile)
      } finally {
        runCatching { document.close() }
      }

      require(outFile.exists() && outFile.length() > 0L) { "Failed to generate PDF file" }
      PdfOperationOutput(
        toolType = PdfToolType.IMAGE_TO_PDF,
        files = listOf(outFile),
        originalBytes = totalSourceBytes,
        outputBytes = outFile.length()
      )
    }
  }

  suspend fun splitPdf(
    sourcePdf: File,
    mode: SplitModeType,
    rangeSpec: String = "",
    chunkSize: Int = 1,
    outputBaseName: String = ""
  ): Result<PdfOperationOutput> = withContext(Dispatchers.IO) {
    runCatching {
      require(sourcePdf.exists() && sourcePdf.length() > 0L) { "Source PDF not found" }
      ensureInitialized()

      val safeBase = sanitizeFileName(
        outputBaseName.ifBlank { sourcePdf.nameWithoutExtension }
      ).ifBlank { "Split" }

      val createdFiles = mutableListOf<File>()
      PDDocument.load(sourcePdf).use { srcDoc ->
        val total = srcDoc.numberOfPages
        require(total > 0) { "PDF has no pages" }

        when (mode) {
          SplitModeType.PAGE_RANGE -> {
            val pages = parsePageRanges(rangeSpec, total)
            require(pages.isNotEmpty()) { "Invalid page range" }
            val outFile = uniqueTargetFile(outputDir, "${safeBase}_pages.pdf")
            PDDocument().use { dst ->
              for (p in pages) {
                dst.importPage(srcDoc.getPage(p - 1))
              }
              dst.save(outFile)
            }
            createdFiles.add(outFile)
          }

          SplitModeType.EVERY_PAGE -> {
            for (i in 0 until total) {
              val outFile = uniqueTargetFile(outputDir, "${safeBase}_p${i + 1}.pdf")
              PDDocument().use { dst ->
                dst.importPage(srcDoc.getPage(i))
                dst.save(outFile)
              }
              createdFiles.add(outFile)
            }
          }

          SplitModeType.FIXED_CHUNKS -> {
            val step = chunkSize.coerceIn(1, total)
            var part = 1
            var start = 0
            while (start < total) {
              val end = min(start + step, total)
              val outFile = uniqueTargetFile(outputDir, "${safeBase}_part${part}.pdf")
              PDDocument().use { dst ->
                for (i in start until end) {
                  dst.importPage(srcDoc.getPage(i))
                }
                dst.save(outFile)
              }
              createdFiles.add(outFile)
              part++
              start = end
            }
          }
        }
      }

      val totalOutBytes = createdFiles.sumOf { it.length() }
      PdfOperationOutput(
        toolType = PdfToolType.SPLIT_PDF,
        files = createdFiles,
        originalBytes = sourcePdf.length(),
        outputBytes = totalOutBytes
      )
    }
  }

  suspend fun inspectPdf(sourcePdf: File): Result<PdfInspectionResult> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(sourcePdf.exists() && sourcePdf.length() > 0L) { "Source PDF not found" }
        ensureInitialized()

        val pagePreviews = mutableListOf<PdfPagePreviewItem>()
        val embeddedImages = mutableListOf<PdfEmbeddedImageItem>()
        var pageCount = 0

        try {
          PDDocument.load(sourcePdf).use { doc ->
            pageCount = doc.numberOfPages
            for (i in 0 until pageCount) {
              val pageNum = i + 1
              val page = doc.getPage(i)
              val resources = page.resources
              if (resources != null) {
                for (name in resources.xObjectNames) {
                  val xObj = runCatching { resources.getXObject(name) }.getOrNull()
                  if (xObj is PDImageXObject) {
                    val thumb = runCatching {
                      val rawBmp = xObj.image
                      scaleDownForThumbnail(rawBmp, maxEdge = 220)
                    }.getOrNull()
                    embeddedImages.add(
                      PdfEmbeddedImageItem(
                        id = "${pageNum}_${name.name}",
                        pageNumber = pageNum,
                        xObjectName = name.name,
                        widthPx = xObj.width,
                        heightPx = xObj.height,
                        thumbnail = thumb
                      )
                    )
                  }
                }
              }
            }
          }
        } catch (_: InvalidPasswordException) {
          return@runCatching PdfInspectionResult(
            pageCount = 0,
            pages = emptyList(),
            embeddedImages = emptyList(),
            isPasswordProtected = true
          )
        }

        // Render page thumbnails via native PdfRenderer where available (gracefully null in JVM tests)
        val renderedThumbs = renderPageThumbnails(sourcePdf, pageCount, maxThumbWidth = 220)
        for (p in 1..pageCount) {
          pagePreviews.add(
            PdfPagePreviewItem(
              pageNumber = p,
              thumbnail = renderedThumbs[p]
            )
          )
        }

        PdfInspectionResult(
          pageCount = pageCount,
          pages = pagePreviews,
          embeddedImages = embeddedImages,
          isPasswordProtected = false
        )
      }
    }

  suspend fun removeEmbeddedImagesAndPages(
    sourcePdf: File,
    imagesToRemove: List<PdfEmbeddedImageItem>,
    pagesToRemove: Set<Int>,
    outputFileName: String = ""
  ): Result<PdfOperationOutput> = withContext(Dispatchers.IO) {
    runCatching {
      require(sourcePdf.exists() && sourcePdf.length() > 0L) { "Source PDF not found" }
      require(imagesToRemove.isNotEmpty() || pagesToRemove.isNotEmpty()) {
        "Select at least one image or page to remove"
      }
      ensureInitialized()

      val targetName = ensurePdfExtension(
        sanitizeFileName(
          outputFileName.ifBlank { "${sourcePdf.nameWithoutExtension}_cleaned.pdf" }
        )
      )
      val outFile = uniqueTargetFile(outputDir, targetName)
      var removedCount = 0

      val imagesByPage = imagesToRemove.groupBy({ it.pageNumber }, { it.xObjectName })

      PDDocument.load(sourcePdf).use { doc ->
        val total = doc.numberOfPages
        require(pagesToRemove.size < total) { "Cannot delete all pages from a PDF" }

        for ((pageNum, xObjNamesList) in imagesByPage) {
          if (pageNum in pagesToRemove) continue
          val pageIndex = pageNum - 1
          if (pageIndex !in 0 until total) continue
          val targetNames = xObjNamesList.toSet()
          val page = doc.getPage(pageIndex)

          val parser = PDFStreamParser(page)
          parser.parse()
          val tokens = parser.tokens
          val filteredTokens = ArrayList<Any>(tokens.size)
          var i = 0
          while (i < tokens.size) {
            val token = tokens[i]
            val nextToken = tokens.getOrNull(i + 1)
            if (token is COSName &&
              targetNames.contains(token.name) &&
              nextToken is Operator &&
              nextToken.name == "Do"
            ) {
              removedCount++
              i += 2
              continue
            }
            filteredTokens.add(token)
            i++
          }

          val newStream = PDStream(doc)
          newStream.createOutputStream(COSName.FLATE_DECODE).use { out ->
            val writer = ContentStreamWriter(out)
            writer.writeTokens(filteredTokens)
          }
          page.setContents(newStream)

          val xObjDict = page.resources?.cosObject?.getCOSDictionary(COSName.XOBJECT)
          if (xObjDict is COSDictionary) {
            for (nameStr in targetNames) {
              xObjDict.removeItem(COSName.getPDFName(nameStr))
            }
          }
        }

        val sortedDeleteIndices = pagesToRemove
          .map { it - 1 }
          .filter { it in 0 until doc.numberOfPages }
          .sortedDescending()
        for (idx in sortedDeleteIndices) {
          doc.removePage(idx)
          removedCount++
        }

        doc.save(outFile)
      }

      require(outFile.exists() && outFile.length() > 0L) { "Failed to save cleaned PDF" }
      PdfOperationOutput(
        toolType = PdfToolType.CLEAN_IMAGES_PAGES,
        files = listOf(outFile),
        originalBytes = sourcePdf.length(),
        outputBytes = outFile.length(),
        removedCount = removedCount
      )
    }
  }

  suspend fun compressPdf(
    sourcePdf: File,
    level: CompressionLevel,
    outputFileName: String = ""
  ): Result<PdfOperationOutput> = withContext(Dispatchers.IO) {
    runCatching {
      require(sourcePdf.exists() && sourcePdf.length() > 0L) { "Source PDF not found" }
      ensureInitialized()

      val originalSize = sourcePdf.length()
      val targetName = ensurePdfExtension(
        sanitizeFileName(
          outputFileName.ifBlank { "${sourcePdf.nameWithoutExtension}_compressed.pdf" }
        )
      )
      val outFile = uniqueTargetFile(outputDir, targetName)

      val tempXObjOut = File(context.cacheDir, "compress_xobj_${System.currentTimeMillis()}.pdf")
      try {
        PDDocument.load(sourcePdf).use { doc ->
          doc.documentInformation = PDDocumentInformation()
          doc.documentCatalog.metadata = null

          for (i in 0 until doc.numberOfPages) {
            val page = doc.getPage(i)
            val resources = page.resources ?: continue
            val names = resources.xObjectNames.toList()
            for (name in names) {
              val xObj = runCatching { resources.getXObject(name) }.getOrNull()
              if (xObj is PDImageXObject) {
                runCatching {
                  val bmp = xObj.image ?: return@runCatching
                  val scaled = downscaleBitmap(bmp, level.maxDimensionPx)
                  try {
                    val compressedImg = JPEGFactory.createFromImage(doc, scaled, level.jpegQuality)
                    resources.put(name, compressedImg)
                  } finally {
                    if (scaled !== bmp && !scaled.isRecycled) scaled.recycle()
                    if (!bmp.isRecycled) bmp.recycle()
                  }
                }
              }
            }
          }
          doc.save(tempXObjOut)
        }

        var chosenFile = tempXObjOut
        if ((!chosenFile.exists() || chosenFile.length() >= (originalSize * 0.94).toLong()) &&
          level != CompressionLevel.LIGHT
        ) {
          val tempRasterOut = File(context.cacheDir, "compress_raster_${System.currentTimeMillis()}.pdf")
          val rasterSuccess = tryRasterCompressPdf(sourcePdf, tempRasterOut, level)
          if (rasterSuccess && tempRasterOut.exists() && tempRasterOut.length() > 0L &&
            (!chosenFile.exists() || tempRasterOut.length() < chosenFile.length())
          ) {
            chosenFile.delete()
            chosenFile = tempRasterOut
          } else {
            tempRasterOut.delete()
          }
        }

        if (chosenFile.exists() && chosenFile.length() > 0L && chosenFile.length() < originalSize) {
          chosenFile.copyTo(outFile, overwrite = true)
        } else {
          sourcePdf.copyTo(outFile, overwrite = true)
        }
        chosenFile.delete()
      } finally {
        if (tempXObjOut.exists()) tempXObjOut.delete()
      }

      PdfOperationOutput(
        toolType = PdfToolType.COMPRESS_PDF,
        files = listOf(outFile),
        originalBytes = originalSize,
        outputBytes = outFile.length()
      )
    }
  }

  suspend fun mergePdfs(
    sourcePdfs: List<File>,
    outputFileName: String = ""
  ): Result<PdfOperationOutput> = withContext(Dispatchers.IO) {
    runCatching {
      require(sourcePdfs.size >= 2) { "Select at least 2 PDF files to merge" }
      ensureInitialized()

      val targetName = ensurePdfExtension(
        sanitizeFileName(
          outputFileName.ifBlank { defaultTimestampName("Merged") }
        )
      )
      val outFile = uniqueTargetFile(outputDir, targetName)
      val totalOriginalBytes = sourcePdfs.sumOf { it.length() }

      val merger = PDFMergerUtility()
      for (file in sourcePdfs) {
        require(file.exists() && file.length() > 0L) { "Missing file: ${file.name}" }
        merger.addSource(file)
      }
      merger.destinationFileName = outFile.absolutePath
      try {
        merger.mergeDocuments(MemoryUsageSetting.setupTempFileOnly())
      } catch (_: InvalidPasswordException) {
        throw IllegalStateException("One or more PDF files are password-protected. Unlock them first.")
      }

      require(outFile.exists() && outFile.length() > 0L) { "Failed to merge PDFs" }
      PdfOperationOutput(
        toolType = PdfToolType.MERGE_PDF,
        files = listOf(outFile),
        originalBytes = totalOriginalBytes,
        outputBytes = outFile.length()
      )
    }
  }

  suspend fun unlockPdf(
    sourcePdf: File,
    password: String,
    outputFileName: String = ""
  ): Result<PdfOperationOutput> = withContext(Dispatchers.IO) {
    runCatching {
      require(sourcePdf.exists() && sourcePdf.length() > 0L) { "Source PDF not found" }
      ensureInitialized()

      val targetName = ensurePdfExtension(
        sanitizeFileName(
          outputFileName.ifBlank { "${sourcePdf.nameWithoutExtension}_unlocked" }
        )
      )
      val outFile = uniqueTargetFile(outputDir, targetName)

      try {
        PDDocument.load(sourcePdf, password).use { doc ->
          doc.isAllSecurityToBeRemoved = true
          doc.save(outFile)
        }
      } catch (_: InvalidPasswordException) {
        throw IllegalArgumentException("WRONG_PASSWORD")
      }

      require(outFile.exists() && outFile.length() > 0L) { "Failed to save unlocked PDF" }
      PdfOperationOutput(
        toolType = PdfToolType.UNLOCK_PDF,
        files = listOf(outFile),
        originalBytes = sourcePdf.length(),
        outputBytes = outFile.length()
      )
    }
  }

  suspend fun protectPdf(
    sourcePdf: File,
    openPassword: String,
    disallowCopyAndPrint: Boolean = false,
    outputFileName: String = ""
  ): Result<PdfOperationOutput> = withContext(Dispatchers.IO) {
    runCatching {
      require(sourcePdf.exists() && sourcePdf.length() > 0L) { "Source PDF not found" }
      require(openPassword.isNotBlank()) { "Password cannot be empty" }
      ensureInitialized()

      val targetName = ensurePdfExtension(
        sanitizeFileName(
          outputFileName.ifBlank { "${sourcePdf.nameWithoutExtension}_protected" }
        )
      )
      val outFile = uniqueTargetFile(outputDir, targetName)

      PDDocument.load(sourcePdf).use { doc ->
        val access = AccessPermission().apply {
          setCanPrint(!disallowCopyAndPrint)
          setCanPrintDegraded(!disallowCopyAndPrint)
          setCanExtractContent(!disallowCopyAndPrint)
          setCanModify(!disallowCopyAndPrint)
          setCanModifyAnnotations(!disallowCopyAndPrint)
        }
        val policy = StandardProtectionPolicy(openPassword, openPassword, access).apply {
          encryptionKeyLength = 128
        }
        doc.protect(policy)
        doc.save(outFile)
      }

      require(outFile.exists() && outFile.length() > 0L) { "Failed to encrypt PDF" }
      PdfOperationOutput(
        toolType = PdfToolType.PROTECT_PDF,
        files = listOf(outFile),
        originalBytes = sourcePdf.length(),
        outputBytes = outFile.length()
      )
    }
  }

  suspend fun applyWatermark(
    sourcePdf: File,
    mode: WatermarkMode,
    text: String,
    textColorInt: Int,
    isBold: Boolean,
    imageUri: Uri?,
    opacity: Float,
    scaleFraction: Float,
    rotationDeg: Int,
    position: WatermarkPosition,
    pageRangeSpec: String = "",
    outputFileName: String = ""
  ): Result<PdfOperationOutput> = withContext(Dispatchers.IO) {
    runCatching {
      require(sourcePdf.exists() && sourcePdf.length() > 0L) { "Source PDF not found" }
      ensureInitialized()

      val stampBitmap: Bitmap = when (mode) {
        WatermarkMode.TEXT -> {
          require(text.isNotBlank()) { "Watermark text cannot be empty" }
          renderTextWatermarkBitmap(text = text.trim(), colorInt = textColorInt, isBold = isBold)
        }
        WatermarkMode.IMAGE -> {
          requireNotNull(imageUri) { "Select a watermark image first" }
          decodeBitmapRespectingExif(imageUri, maxEdgePx = 1400)
            ?: throw IllegalStateException("Unable to decode watermark image")
        }
      }

      val targetName = ensurePdfExtension(
        sanitizeFileName(
          outputFileName.ifBlank { "${sourcePdf.nameWithoutExtension}_watermarked" }
        )
      )
      val outFile = uniqueTargetFile(outputDir, targetName)

      try {
        PDDocument.load(sourcePdf).use { doc ->
          val totalPages = doc.numberOfPages
          require(totalPages > 0) { "PDF has no pages" }
          val targetPages = if (pageRangeSpec.isBlank()) {
            (1..totalPages).toSet()
          } else {
            parsePageRanges(pageRangeSpec, totalPages).toSet().ifEmpty { (1..totalPages).toSet() }
          }

          val pdStamp = LosslessFactory.createFromImage(doc, stampBitmap)
          val extGs = PDExtendedGraphicsState().apply {
            nonStrokingAlphaConstant = opacity.coerceIn(0.05f, 1.0f)
          }
          val aspect = stampBitmap.height.toFloat().coerceAtLeast(1f) /
            stampBitmap.width.toFloat().coerceAtLeast(1f)
          val clampedScale = scaleFraction.coerceIn(0.15f, 0.95f)
          val thetaRad = Math.toRadians(rotationDeg.toDouble())

          for (pageNum in targetPages) {
            val page = doc.getPage(pageNum - 1)
            val box = page.cropBox ?: page.mediaBox ?: PDRectangle.A4
            val pageW = box.width.coerceAtLeast(1f)
            val pageH = box.height.coerceAtLeast(1f)

            PDPageContentStream(
              doc,
              page,
              PDPageContentStream.AppendMode.APPEND,
              true,
              true
            ).use { stream ->
              stream.setGraphicsStateParameters(extGs)

              when (position) {
                WatermarkPosition.CENTER -> {
                  var drawW = pageW * clampedScale
                  var drawH = drawW * aspect
                  if (drawH > pageH * 0.85f) {
                    drawH = pageH * 0.85f
                    drawW = drawH / aspect
                  }
                  drawRotatedCenteredImage(
                    stream = stream,
                    image = pdStamp,
                    centerX = box.lowerLeftX + pageW * 0.5f,
                    centerY = box.lowerLeftY + pageH * 0.5f,
                    drawW = drawW,
                    drawH = drawH,
                    thetaRad = thetaRad
                  )
                }

                WatermarkPosition.BOTTOM_CORNER -> {
                  val cornerScale = min(clampedScale, 0.42f)
                  val drawW = pageW * cornerScale
                  val drawH = drawW * aspect
                  val margin = 28f
                  val cx = box.lowerLeftX + pageW - margin - drawW * 0.5f
                  val cy = box.lowerLeftY + margin + drawH * 0.5f
                  drawRotatedCenteredImage(
                    stream = stream,
                    image = pdStamp,
                    centerX = cx,
                    centerY = cy,
                    drawW = drawW,
                    drawH = drawH,
                    thetaRad = thetaRad
                  )
                }

                WatermarkPosition.TILED -> {
                  val tileScale = (clampedScale * 0.55f).coerceIn(0.16f, 0.42f)
                  val drawW = pageW * tileScale
                  val drawH = drawW * aspect
                  val cols = 2
                  val rows = 3
                  for (r in 0 until rows) {
                    for (c in 0 until cols) {
                      val cx = box.lowerLeftX + pageW * ((c + 0.5f) / cols)
                      val cy = box.lowerLeftY + pageH * ((r + 0.5f) / rows)
                      drawRotatedCenteredImage(
                        stream = stream,
                        image = pdStamp,
                        centerX = cx,
                        centerY = cy,
                        drawW = drawW,
                        drawH = drawH,
                        thetaRad = thetaRad
                      )
                    }
                  }
                }
              }
            }
          }

          doc.save(outFile)
        }
      } finally {
        if (!stampBitmap.isRecycled) stampBitmap.recycle()
      }

      require(outFile.exists() && outFile.length() > 0L) { "Failed to apply watermark" }
      PdfOperationOutput(
        toolType = PdfToolType.WATERMARK_PDF,
        files = listOf(outFile),
        originalBytes = sourcePdf.length(),
        outputBytes = outFile.length()
      )
    }
  }

  suspend fun organizePdf(
    sourcePdf: File,
    pageItems: List<OrganizePageItem>,
    outputFileName: String = ""
  ): Result<PdfOperationOutput> = withContext(Dispatchers.IO) {
    runCatching {
      require(sourcePdf.exists() && sourcePdf.length() > 0L) { "Source PDF not found" }
      val activePages = pageItems.filter { !it.isRemoved }
      require(activePages.isNotEmpty()) { "Keep at least one page in the document" }
      ensureInitialized()

      val targetName = ensurePdfExtension(
        sanitizeFileName(
          outputFileName.ifBlank { "${sourcePdf.nameWithoutExtension}_organized" }
        )
      )
      val outFile = uniqueTargetFile(outputDir, targetName)

      PDDocument.load(sourcePdf).use { src ->
        val total = src.numberOfPages
        PDDocument().use { dst ->
          for (item in activePages) {
            val idx = item.originalPageNumber - 1
            if (idx !in 0 until total) continue
            val imported = dst.importPage(src.getPage(idx))
            val normalizedRot = (((imported.rotation + item.rotationDeg) % 360) + 360) % 360
            imported.rotation = normalizedRot
          }
          require(dst.numberOfPages > 0) { "Keep at least one page in the document" }
          dst.save(outFile)
        }
      }

      require(outFile.exists() && outFile.length() > 0L) { "Failed to save organized PDF" }
      PdfOperationOutput(
        toolType = PdfToolType.ORGANIZE_PDF,
        files = listOf(outFile),
        originalBytes = sourcePdf.length(),
        outputBytes = outFile.length(),
        removedCount = pageItems.count { it.isRemoved }
      )
    }
  }

  private fun drawRotatedCenteredImage(
    stream: PDPageContentStream,
    image: PDImageXObject,
    centerX: Float,
    centerY: Float,
    drawW: Float,
    drawH: Float,
    thetaRad: Double
  ) {
    stream.saveGraphicsState()
    val matrix = com.tom_roush.pdfbox.util.Matrix.getRotateInstance(thetaRad, centerX, centerY)
    stream.transform(matrix)
    stream.drawImage(image, -drawW * 0.5f, -drawH * 0.5f, drawW, drawH)
    stream.restoreGraphicsState()
  }

  private fun renderTextWatermarkBitmap(text: String, colorInt: Int, isBold: Boolean): Bitmap {
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = colorInt
      textSize = 72f
      typeface = Typeface.create(Typeface.DEFAULT, if (isBold) Typeface.BOLD else Typeface.NORMAL)
    }
    val maxWidthPx = 900
    val staticLayout = StaticLayout.Builder
      .obtain(text, 0, text.length, paint, maxWidthPx)
      .setAlignment(Layout.Alignment.ALIGN_CENTER)
      .setIncludePad(false)
      .build()

    var longestLine = 0f
    for (i in 0 until staticLayout.lineCount) {
      longestLine = max(longestLine, staticLayout.getLineWidth(i))
    }
    val pad = 28
    val width = (longestLine.roundToInt() + pad * 2).coerceIn(64, maxWidthPx + pad * 2)
    val height = (staticLayout.height + pad * 2).coerceAtLeast(64)

    val centeredLayout = StaticLayout.Builder
      .obtain(text, 0, text.length, paint, width - pad * 2)
      .setAlignment(Layout.Alignment.ALIGN_CENTER)
      .setIncludePad(false)
      .build()

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.TRANSPARENT)
    canvas.save()
    canvas.translate(pad.toFloat(), pad.toFloat())
    centeredLayout.draw(canvas)
    canvas.restore()
    return bitmap
  }

  private fun tryRasterCompressPdf(
    sourcePdf: File,
    outFile: File,
    level: CompressionLevel
  ): Boolean {
    return runCatching {
      ensureInitialized()
      ParcelFileDescriptor.open(sourcePdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
        PdfRenderer(pfd).use { renderer ->
          val count = renderer.pageCount
          if (count <= 0) return false
          PDDocument().use { outDoc ->
            for (idx in 0 until count) {
              renderer.openPage(idx).use { page ->
                val srcW = page.width.coerceAtLeast(100)
                val srcH = page.height.coerceAtLeast(100)
                val maxAllowed = level.maxDimensionPx.toFloat()
                val baseScale = level.renderScale
                val targetW = (srcW * baseScale).coerceAtMost(maxAllowed).roundToInt().coerceAtLeast(120)
                val targetH = ((targetW.toFloat() / srcW.toFloat()) * srcH.toFloat()).roundToInt().coerceAtLeast(120)

                val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                try {
                  bmp.eraseColor(Color.WHITE)
                  page.render(bmp, Rect(0, 0, targetW, targetH), null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                  val pdPage = PDPage(PDRectangle(srcW.toFloat(), srcH.toFloat()))
                  outDoc.addPage(pdPage)
                  val imgObj = JPEGFactory.createFromImage(outDoc, bmp, level.jpegQuality)
                  PDPageContentStream(outDoc, pdPage).use { stream ->
                    stream.drawImage(imgObj, 0f, 0f, srcW.toFloat(), srcH.toFloat())
                  }
                } finally {
                  if (!bmp.isRecycled) bmp.recycle()
                }
              }
            }
            outDoc.save(outFile)
          }
          true
        }
      }
    }.getOrDefault(false)
  }

  private fun renderPageThumbnails(
    sourcePdf: File,
    expectedPages: Int,
    maxThumbWidth: Int
  ): Map<Int, Bitmap> {
    val map = mutableMapOf<Int, Bitmap>()
    runCatching {
      ParcelFileDescriptor.open(sourcePdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
        PdfRenderer(pfd).use { renderer ->
          val limit = min(renderer.pageCount, expectedPages).coerceAtMost(60)
          for (i in 0 until limit) {
            renderer.openPage(i).use { page ->
              val w = maxThumbWidth.coerceAtLeast(80)
              val h = ((w.toFloat() / page.width.coerceAtLeast(1)) * page.height.coerceAtLeast(1))
                .roundToInt()
                .coerceAtLeast(80)
              val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
              bmp.eraseColor(Color.WHITE)
              page.render(bmp, Rect(0, 0, w, h), null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
              map[i + 1] = bmp
            }
          }
        }
      }
    }
    return map
  }

  private fun decodeBitmapRespectingExif(uri: Uri, maxEdgePx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openUriInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxEdgePx * 2) {
      sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply {
      inSampleSize = sampleSize
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val rawBitmap = openUriInputStream(uri)?.use {
      BitmapFactory.decodeStream(it, null, decodeOpts)
    } ?: return null

    val orientation = runCatching {
      openUriInputStream(uri)?.use { ins ->
        ExifInterface(ins).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL
        )
      }
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    val rotated = applyExifTransform(rawBitmap, orientation)
    val scaled = downscaleBitmap(rotated, maxEdgePx)
    if (rotated !== rawBitmap && scaled !== rotated && !rotated.isRecycled) {
      rotated.recycle()
    }
    return scaled
  }

  private fun applyExifTransform(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
      else -> return bitmap
    }
    val out = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (out !== bitmap && !bitmap.isRecycled) bitmap.recycle()
    return out
  }

  private fun downscaleBitmap(bitmap: Bitmap, maxEdgePx: Int): Bitmap {
    val maxSide = max(bitmap.width, bitmap.height)
    if (maxSide <= maxEdgePx) return bitmap
    val ratio = maxEdgePx.toFloat() / maxSide.toFloat()
    val dstW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
    val dstH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, dstW, dstH, true)
  }

  private fun scaleDownForThumbnail(bitmap: Bitmap?, maxEdge: Int): Bitmap? {
    if (bitmap == null) return null
    val scaled = downscaleBitmap(bitmap, maxEdge)
    if (scaled !== bitmap && !bitmap.isRecycled) bitmap.recycle()
    return scaled
  }

  private fun openUriInputStream(uri: Uri) = when (uri.scheme) {
    "file" -> uri.path?.let { p -> File(p).takeIf { it.exists() }?.let(::FileInputStream) }
    else -> context.contentResolver.openInputStream(uri)
  }

  private fun queryUriSize(uri: Uri): Long {
    if (uri.scheme == "file" && uri.path != null) {
      return File(uri.path!!).length()
    }
    return runCatching {
      context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length.coerceAtLeast(0L) }
    }.getOrNull() ?: 0L
  }

  companion object {
    @Volatile
    private var pdfBoxInitialized = false

    fun initPdfBox(context: Context) {
      if (pdfBoxInitialized) return
      synchronized(this) {
        if (!pdfBoxInitialized) {
          runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
          pdfBoxInitialized = true
        }
      }
    }

    fun parsePageRanges(spec: String, totalPages: Int): List<Int> {
      if (totalPages <= 0 || spec.isBlank()) return emptyList()
      val result = LinkedHashSet<Int>()
      val tokens = spec.split(",", "،", ";", " ")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
      for (token in tokens) {
        if (token.contains("-")) {
          val parts = token.split("-").map { it.trim().toIntOrNull() }
          if (parts.size == 2 && parts[0] != null && parts[1] != null) {
            val start = parts[0]!!.coerceIn(1, totalPages)
            val end = parts[1]!!.coerceIn(1, totalPages)
            val range = if (start <= end) start..end else end..start
            for (p in range) result.add(p)
          }
        } else {
          val single = token.toIntOrNull()
          if (single != null && single in 1..totalPages) {
            result.add(single)
          }
        }
      }
      return result.toList()
    }

    fun sanitizeFileName(raw: String): String {
      return raw.trim()
        .replace(Regex("[\\\\/:*?\"<>|]"), "_")
        .replace(Regex("\\s+"), "_")
        .trim('_')
    }

    fun ensurePdfExtension(name: String): String {
      return if (name.endsWith(".pdf", ignoreCase = true)) name else "$name.pdf"
    }

    fun uniqueTargetFile(dir: File, desiredName: String): File {
      var candidate = File(dir, desiredName)
      if (!candidate.exists()) return candidate
      val stem = desiredName.substringBeforeLast('.')
      val ext = desiredName.substringAfterLast('.', "pdf")
      var idx = 1
      while (candidate.exists()) {
        candidate = File(dir, "${stem}_$idx.$ext")
        idx++
      }
      return candidate
    }

    fun defaultTimestampName(prefix: String): String {
      val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
      return "${prefix}_$stamp"
    }
  }
}
