package com.example.documentviewer.pdftools.ui

import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.CallMerge
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.documentviewer.model.DocumentDescriptor
import com.example.documentviewer.model.DocumentFormat
import com.example.documentviewer.pdftools.PdfToolType
import com.example.documentviewer.ui.LocalAppLanguage
import com.example.ui.theme.AccessAccent
import com.example.ui.theme.CodeAccent
import com.example.ui.theme.ExcelAccent
import com.example.ui.theme.HtmlAccent
import com.example.ui.theme.PdfAccent
import com.example.ui.theme.PptAccent
import com.example.ui.theme.WordAccent

private data class PdfToolCardSpec(
  val type: PdfToolType,
  val titleRes: Int,
  val descRes: Int,
  val icon: ImageVector,
  val accent: Color,
  val testTag: String
)

@Composable
fun PdfToolsTabContent(
  recentPdfDocuments: List<DocumentDescriptor>,
  gridColumns: Int,
  onSelectTool: (PdfToolType) -> Unit,
  onQuickOpenPdfWithTool: (DocumentDescriptor, PdfToolType) -> Unit,
  modifier: Modifier = Modifier
) {
  val specs = remember {
    listOf(
      PdfToolCardSpec(
        type = PdfToolType.IMAGE_TO_PDF,
        titleRes = R.string.tool_image_to_pdf_title,
        descRes = R.string.tool_image_to_pdf_desc,
        icon = Icons.Outlined.AddPhotoAlternate,
        accent = WordAccent,
        testTag = "tool_card_image_to_pdf"
      ),
      PdfToolCardSpec(
        type = PdfToolType.MERGE_PDF,
        titleRes = R.string.tool_merge_pdf_title,
        descRes = R.string.tool_merge_pdf_desc,
        icon = Icons.Outlined.CallMerge,
        accent = CodeAccent,
        testTag = "tool_card_merge_pdf"
      ),
      PdfToolCardSpec(
        type = PdfToolType.SPLIT_PDF,
        titleRes = R.string.tool_split_pdf_title,
        descRes = R.string.tool_split_pdf_desc,
        icon = Icons.Outlined.ContentCut,
        accent = PptAccent,
        testTag = "tool_card_split_pdf"
      ),
      PdfToolCardSpec(
        type = PdfToolType.WATERMARK_PDF,
        titleRes = R.string.tool_watermark_pdf_title,
        descRes = R.string.tool_watermark_pdf_desc,
        icon = Icons.Outlined.BrandingWatermark,
        accent = HtmlAccent,
        testTag = "tool_card_watermark_pdf"
      ),
      PdfToolCardSpec(
        type = PdfToolType.UNLOCK_PDF,
        titleRes = R.string.tool_unlock_pdf_title,
        descRes = R.string.tool_unlock_pdf_desc,
        icon = Icons.Outlined.LockOpen,
        accent = AccessAccent,
        testTag = "tool_card_unlock_pdf"
      ),
      PdfToolCardSpec(
        type = PdfToolType.PROTECT_PDF,
        titleRes = R.string.tool_protect_pdf_title,
        descRes = R.string.tool_protect_pdf_desc,
        icon = Icons.Outlined.Lock,
        accent = Color(0xFF475569),
        testTag = "tool_card_protect_pdf"
      ),
      PdfToolCardSpec(
        type = PdfToolType.ORGANIZE_PDF,
        titleRes = R.string.tool_organize_pdf_title,
        descRes = R.string.tool_organize_pdf_desc,
        icon = Icons.Outlined.RotateRight,
        accent = Color(0xFF0F766E),
        testTag = "tool_card_organize_pdf"
      ),
      PdfToolCardSpec(
        type = PdfToolType.CLEAN_IMAGES_PAGES,
        titleRes = R.string.tool_clean_pdf_title,
        descRes = R.string.tool_clean_pdf_desc,
        icon = Icons.Outlined.HideImage,
        accent = PdfAccent,
        testTag = "tool_card_clean_pdf"
      ),
      PdfToolCardSpec(
        type = PdfToolType.COMPRESS_PDF,
        titleRes = R.string.tool_compress_pdf_title,
        descRes = R.string.tool_compress_pdf_desc,
        icon = Icons.Outlined.Compress,
        accent = ExcelAccent,
        testTag = "tool_card_compress_pdf"
      )
    )
  }

  val pdfFiles = remember(recentPdfDocuments) {
    recentPdfDocuments.filter { it.format == DocumentFormat.PDF }.take(12)
  }

  LazyVerticalGrid(
    columns = GridCells.Fixed(gridColumns.coerceAtLeast(1)),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier.testTag("pdf_tools_grid")
  ) {
    item(span = { GridItemSpan(maxLineSpan) }) {
      StudioHeaderBanner()
    }

    items(specs, key = { it.type.name }) { spec ->
      PdfToolActionCard(
        spec = spec,
        onClick = { onSelectTool(spec.type) }
      )
    }

    if (pdfFiles.isNotEmpty()) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = stringResource(R.string.tool_recent_pdfs_section),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      items(pdfFiles, key = { "tool_pdf_${it.documentKey}" }) { pdfDoc ->
        QuickPdfToolRow(
          descriptor = pdfDoc,
          onSplit = { onQuickOpenPdfWithTool(pdfDoc, PdfToolType.SPLIT_PDF) },
          onWatermark = { onQuickOpenPdfWithTool(pdfDoc, PdfToolType.WATERMARK_PDF) },
          onUnlock = { onQuickOpenPdfWithTool(pdfDoc, PdfToolType.UNLOCK_PDF) },
          onCompress = { onQuickOpenPdfWithTool(pdfDoc, PdfToolType.COMPRESS_PDF) }
        )
      }
    }
  }
}

@Composable
private fun StudioHeaderBanner() {
  val primaryContainer = MaterialTheme.colorScheme.primaryContainer
  val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
  Surface(
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.horizontalGradient(
            listOf(
              primaryContainer.copy(alpha = 0.85f),
              secondaryContainer.copy(alpha = 0.65f)
            )
          )
        )
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(46.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Outlined.AutoFixHigh,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(24.dp)
          )
        }
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = stringResource(R.string.tools_studio_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
          text = stringResource(R.string.tools_studio_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
private fun PdfToolActionCard(
  spec: PdfToolCardSpec,
  onClick: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, spec.accent.copy(alpha = 0.28f)),
    tonalElevation = 1.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .minimumInteractiveComponentSize()
      .testTag(spec.testTag)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = spec.accent.copy(alpha = 0.13f),
        modifier = Modifier.size(48.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = spec.icon,
            contentDescription = stringResource(spec.titleRes),
            tint = spec.accent,
            modifier = Modifier.size(26.dp)
          )
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = stringResource(spec.titleRes),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = stringResource(spec.descRes),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
private fun QuickPdfToolRow(
  descriptor: DocumentDescriptor,
  onSplit: () -> Unit,
  onWatermark: () -> Unit,
  onUnlock: () -> Unit,
  onCompress: () -> Unit
) {
  val context = LocalContext.current
  val lang = LocalAppLanguage.current
  val sizeText = remember(descriptor.sizeBytes, lang) {
    if (descriptor.sizeBytes > 0L) Formatter.formatShortFileSize(context, descriptor.sizeBytes) else ""
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    tonalElevation = 1.dp,
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(
          imageVector = Icons.Outlined.PictureAsPdf,
          contentDescription = null,
          tint = PdfAccent,
          modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = descriptor.displayName,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          if (sizeText.isNotEmpty()) {
            Text(
              text = sizeText,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        MiniToolPill(
          label = stringResource(R.string.tool_split_pdf_title),
          accent = PptAccent,
          onClick = onSplit,
          modifier = Modifier.weight(1f)
        )
        MiniToolPill(
          label = stringResource(R.string.tool_watermark_pdf_title),
          accent = HtmlAccent,
          onClick = onWatermark,
          modifier = Modifier.weight(1f)
        )
        MiniToolPill(
          label = stringResource(R.string.tool_unlock_pdf_title),
          accent = AccessAccent,
          onClick = onUnlock,
          modifier = Modifier.weight(1f)
        )
        MiniToolPill(
          label = stringResource(R.string.tool_compress_pdf_title),
          accent = ExcelAccent,
          onClick = onCompress,
          modifier = Modifier.weight(1f)
        )
      }
    }
  }
}

@Composable
private fun MiniToolPill(
  label: String,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = accent.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
      .minimumInteractiveComponentSize()
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}
