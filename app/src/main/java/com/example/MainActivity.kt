package com.example

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.documentviewer.DocumentViewerActivity
import com.example.documentviewer.data.SystemFolderItem
import com.example.documentviewer.data.ThemeMode
import com.example.documentviewer.model.DocumentDescriptor
import com.example.documentviewer.open.DocumentOpenManager
import com.example.documentviewer.pdftools.PdfToolType
import com.example.documentviewer.pdftools.PdfToolsViewModel
import com.example.documentviewer.pdftools.ui.PdfToolWorkspaceSheet
import com.example.documentviewer.ui.HomeScreen
import com.example.documentviewer.ui.HomeTab
import com.example.documentviewer.ui.HomeViewModel
import com.example.documentviewer.ui.LocalizedAppContainer
import com.example.documentviewer.ui.UpdateActionEvent
import com.example.documentviewer.ui.createLocalizedContext
import com.example.documentviewer.ui.resolveTargetLocale
import com.example.documentviewer.update.AppUpdateManager
import com.example.ui.theme.MyApplicationTheme

private class PersistableOpenDocumentContract : ActivityResultContracts.OpenDocument() {
  override fun createIntent(context: Context, input: Array<String>): Intent {
    return super.createIntent(context, input).apply {
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
    }
  }
}

class MainActivity : ComponentActivity() {
  private val homeViewModel: HomeViewModel by viewModels()
  private val pdfToolsViewModel: PdfToolsViewModel by viewModels()
  private var autoPromptedStoragePermission = false
  private var autoPromptedNotificationPermission = false
  private val updateManager by lazy { AppUpdateManager(this) }
  private val openManager by lazy { DocumentOpenManager(this) }

  private fun localizedString(@StringRes resId: Int, vararg args: Any): String {
    val locale = resolveTargetLocale(homeViewModel.uiState.value.settings.appLanguage)
    val ctx = createLocalizedContext(this, locale)
    return if (args.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *args)
  }

  private fun safeStartActivity(
    intent: Intent,
    onActivityNotFound: (() -> Unit)? = null
  ): Boolean {
    return try {
      startActivity(intent)
      true
    } catch (_: SecurityException) {
      Toast.makeText(
        this,
        localizedString(R.string.file_unavailable_reselect),
        Toast.LENGTH_LONG
      ).show()
      false
    } catch (_: ActivityNotFoundException) {
      if (onActivityNotFound != null) {
        onActivityNotFound()
      } else {
        Toast.makeText(
          this,
          localizedString(R.string.error_no_external_app),
          Toast.LENGTH_SHORT
        ).show()
      }
      false
    }
  }

  private fun handleIncomingShareIntent(incoming: Intent?) {
    if (incoming == null) return
    val action = incoming.action
    if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) return

    val uris = openManager.extractAllIncomingUris(incoming)
    if (uris.isEmpty()) return

    val imageUris = uris.filter { openManager.isImageUri(it) }
    val pdfUris = uris.filter { openManager.isPdfUri(it) }

    when {
      imageUris.isNotEmpty() && imageUris.size == uris.size -> {
        homeViewModel.selectTab(HomeTab.TOOLS)
        pdfToolsViewModel.addImageUris(imageUris)
        Toast.makeText(
          this,
          localizedString(R.string.shared_images_loaded_toast, imageUris.size),
          Toast.LENGTH_SHORT
        ).show()
      }
      pdfUris.size >= 2 -> {
        homeViewModel.selectTab(HomeTab.TOOLS)
        pdfToolsViewModel.addMergePdfUris(pdfUris)
        Toast.makeText(
          this,
          localizedString(R.string.shared_pdfs_loaded_toast, pdfUris.size),
          Toast.LENGTH_SHORT
        ).show()
      }
      else -> {
        val targetUri = uris.first()
        homeViewModel.openPickedUri(targetUri, incoming.flags) { descriptor ->
          safeStartActivity(DocumentViewerActivity.createLaunchIntent(this, descriptor))
        }
      }
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    if (savedInstanceState == null) {
      handleIncomingShareIntent(intent)
    }

    setContent {
      val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
      val pdfToolsState by pdfToolsViewModel.uiState.collectAsStateWithLifecycle()
      var targetFolderForImport by remember { mutableStateOf<SystemFolderItem?>(null) }
      var pendingToolForPdfPick by remember { mutableStateOf(PdfToolType.SPLIT_PDF) }
      var pendingSaveDescriptor by remember { mutableStateOf<DocumentDescriptor?>(null) }

      val pickMultipleImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(50)
      ) { uris ->
        if (uris.isNotEmpty()) {
          pdfToolsViewModel.addImageUris(uris)
        }
      }

      val pickWatermarkImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
      ) { uri ->
        if (uri != null) {
          pdfToolsViewModel.setWatermarkImage(uri)
        }
      }

      val pickSinglePdfForToolLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
      ) { uri ->
        if (uri != null) {
          pdfToolsViewModel.selectPdfFromUri(uri, pendingToolForPdfPick)
        }
      }

      val pickMergePdfsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
      ) { uris ->
        if (uris.isNotEmpty()) {
          pdfToolsViewModel.addMergePdfUris(uris)
        }
      }

      val saveToolOutputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
      ) { destUri ->
        val desc = pendingSaveDescriptor
        pendingSaveDescriptor = null
        if (destUri != null && desc != null) {
          pdfToolsViewModel.saveDescriptorToDeviceUri(desc, destUri) { res ->
            res.onSuccess {
              Toast.makeText(
                this@MainActivity,
                localizedString(R.string.file_saved_to_device),
                Toast.LENGTH_SHORT
              ).show()
            }.onFailure {
              Toast.makeText(
                this@MainActivity,
                localizedString(R.string.error_permission_denied),
                Toast.LENGTH_SHORT
              ).show()
            }
          }
        }
      }

      val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
      ) { /* Notification permission result does not block in-app update banner */ }

      LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !autoPromptedNotificationPermission) {
          val granted = ContextCompat.checkSelfPermission(
            this@MainActivity,
            Manifest.permission.POST_NOTIFICATIONS
          ) == PackageManager.PERMISSION_GRANTED
          if (!granted) {
            autoPromptedNotificationPermission = true
            runCatching {
              notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          }
        }
      }

      LaunchedEffect(homeViewModel) {
        homeViewModel.updateActionEvents.collect { event ->
          when (event) {
            is UpdateActionEvent.LaunchApkInstaller -> {
              safeStartActivity(updateManager.buildInstallApkIntent(event.apkFile))
            }
            UpdateActionEvent.RequestInstallPermission -> {
              safeStartActivity(updateManager.buildUnknownSourcesIntent())
            }
          }
        }
      }

      val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
      ) {
        homeViewModel.scanDeviceWithFeedback { folderCount, fileCount ->
          Toast.makeText(
            this@MainActivity,
            localizedString(R.string.scan_complete_toast, folderCount, fileCount),
            Toast.LENGTH_SHORT
          ).show()
        }
      }

      val requestSystemStoragePermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          if (!Environment.isExternalStorageManager()) {
            val appSettingsIntent = Intent(
              Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
              Uri.parse("package:$packageName")
            )
            safeStartActivity(appSettingsIntent) {
              safeStartActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
          }
        } else {
          try {
            storagePermissionLauncher.launch(
              arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
              )
            )
          } catch (_: SecurityException) {
            Toast.makeText(this@MainActivity, localizedString(R.string.error_permission_denied), Toast.LENGTH_SHORT).show()
          } catch (_: ActivityNotFoundException) {
            Toast.makeText(this@MainActivity, localizedString(R.string.error_no_external_app), Toast.LENGTH_SHORT).show()
          }
        }
      }

      val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = PersistableOpenDocumentContract()
      ) { uri ->
        if (uri != null) {
          homeViewModel.openPickedUri(
            uri = uri,
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
          ) { descriptor ->
            safeStartActivity(DocumentViewerActivity.createLaunchIntent(this@MainActivity, descriptor))
          }
        }
      }

      val openDocumentTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
      ) { treeUri ->
        if (treeUri != null) {
          homeViewModel.linkSystemFolderTree(treeUri)
        }
      }

      val addFileToFolderLauncher = rememberLauncherForActivityResult(
        contract = PersistableOpenDocumentContract()
      ) { uri ->
        val folder = targetFolderForImport
        targetFolderForImport = null
        if (uri != null && folder != null) {
          homeViewModel.addDocumentToFolder(uri, folder) {
            Toast.makeText(
              this@MainActivity,
              localizedString(R.string.file_added_to_folder_success),
              Toast.LENGTH_SHORT
            ).show()
          }
        }
      }

      val darkTheme = when (uiState.settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
      }

      LocalizedAppContainer(appLanguage = uiState.settings.appLanguage) { isArabic ->
        MyApplicationTheme(darkTheme = darkTheme) {
          HomeScreen(
            uiState = uiState,
            isArabic = isArabic,
            onPickDocument = { _ ->
              try {
                openDocumentLauncher.launch(DocumentOpenManager.SUPPORTED_PICKER_MIME_TYPES)
              } catch (_: SecurityException) {
                Toast.makeText(this@MainActivity, localizedString(R.string.error_permission_denied), Toast.LENGTH_SHORT).show()
              } catch (_: ActivityNotFoundException) {
                Toast.makeText(this@MainActivity, localizedString(R.string.error_no_external_app), Toast.LENGTH_SHORT).show()
              }
            },
            onOpenDocument = { descriptor ->
              homeViewModel.prepareDescriptorForOpen(
                descriptor = descriptor,
                onReady = { validDescriptor ->
                  safeStartActivity(
                    DocumentViewerActivity.createLaunchIntent(this@MainActivity, validDescriptor)
                  )
                },
                onUnavailable = { message ->
                  Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                }
              )
            },
            onToggleFavorite = homeViewModel::toggleFavorite,
            onRemoveRecent = homeViewModel::removeRecent,
            onSelectTab = { tab ->
              homeViewModel.selectTab(tab)
              if (tab == HomeTab.FOLDERS && !homeViewModel.hasFullStorageAccess() && !autoPromptedStoragePermission) {
                autoPromptedStoragePermission = true
                requestSystemStoragePermission()
              }
            },
            onSelectCategory = homeViewModel::selectCategory,
            onSearchQueryChange = homeViewModel::updateSearchQuery,
            onFoldersSearchQueryChange = homeViewModel::updateFoldersSearchQuery,
            onThemeModeChange = homeViewModel::setThemeMode,
            onLanguageChange = homeViewModel::setAppLanguage,
            onContinuousPdfChange = homeViewModel::setContinuousPdfScroll,
            onKeepScreenOnChange = homeViewModel::setKeepScreenOn,
            onClearHistory = homeViewModel::clearHistory,
            onErrorConsumed = homeViewModel::clearError,
            onCycleSortOrder = homeViewModel::cycleSortOrder,
            onSelectSortOrder = homeViewModel::selectSortOrder,
            onSelectFolder = homeViewModel::selectFolder,
            onLinkSystemFolder = {
              try {
                openDocumentTreeLauncher.launch(null)
              } catch (_: SecurityException) {
                Toast.makeText(this@MainActivity, localizedString(R.string.error_permission_denied), Toast.LENGTH_SHORT).show()
              } catch (_: ActivityNotFoundException) {
                Toast.makeText(this@MainActivity, localizedString(R.string.error_no_external_app), Toast.LENGTH_SHORT).show()
              }
            },
            onRequestStoragePermission = {
              requestSystemStoragePermission()
            },
            onCreateNewFolder = { name, parentFolder ->
              homeViewModel.createNewFolder(name, parentFolder)
              Toast.makeText(
                this@MainActivity,
                localizedString(R.string.folder_created_success),
                Toast.LENGTH_SHORT
              ).show()
            },
            onAddFileToFolder = { folder ->
              targetFolderForImport = folder
              try {
                addFileToFolderLauncher.launch(DocumentOpenManager.SUPPORTED_PICKER_MIME_TYPES)
              } catch (_: SecurityException) {
                Toast.makeText(this@MainActivity, localizedString(R.string.error_permission_denied), Toast.LENGTH_SHORT).show()
              } catch (_: ActivityNotFoundException) {
                Toast.makeText(this@MainActivity, localizedString(R.string.error_no_external_app), Toast.LENGTH_SHORT).show()
              }
            },
            onRescanDevice = {
              if (!homeViewModel.hasFullStorageAccess()) {
                requestSystemStoragePermission()
              }
              homeViewModel.scanDeviceWithFeedback { folderCount, fileCount ->
                Toast.makeText(
                  this@MainActivity,
                  localizedString(R.string.scan_complete_toast, folderCount, fileCount),
                  Toast.LENGTH_SHORT
                ).show()
              }
            },
            onCheckForUpdates = { homeViewModel.checkForUpdates(manual = true) },
            onCancelUpdate = homeViewModel::cancelAppUpdate,
            onRetryUpdateDownload = homeViewModel::startOrRetryUpdateDownload,
            onInstallUpdate = homeViewModel::installDownloadedUpdate,
            onDismissUpdate = homeViewModel::dismissUpdateState,
            onAutoCheckUpdatesChange = homeViewModel::setAutoCheckUpdates,
            onSelectPdfTool = { tool ->
              pdfToolsViewModel.openTool(tool)
            },
            onQuickOpenPdfWithTool = { descriptor, tool ->
              pdfToolsViewModel.selectPdfFromLibrary(descriptor, tool)
            }
          )

          if (pdfToolsState.activeTool != null) {
            PdfToolWorkspaceSheet(
              state = pdfToolsState,
              libraryDocuments = uiState.recentDocuments,
              onDismiss = pdfToolsViewModel::closeTool,
              onPickImages = {
                try {
                  pickMultipleImagesLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                } catch (_: ActivityNotFoundException) {
                  Toast.makeText(this@MainActivity, localizedString(R.string.error_no_external_app), Toast.LENGTH_SHORT).show()
                }
              },
              onRemoveImageAt = pdfToolsViewModel::removeSelectedImage,
              onMoveImageAt = pdfToolsViewModel::moveSelectedImage,
              onImageOutputNameChange = pdfToolsViewModel::updateImageOutputName,
              onImagePageSizeModeChange = pdfToolsViewModel::updateImagePageSizeMode,
              onCreatePdfFromImages = {
                pdfToolsViewModel.runImagesToPdf { homeViewModel.refreshSystemFolders() }
              },
              onPickPdfFromDevice = { tool ->
                pendingToolForPdfPick = tool
                try {
                  pickSinglePdfForToolLauncher.launch(arrayOf("application/pdf"))
                } catch (_: ActivityNotFoundException) {
                  Toast.makeText(this@MainActivity, localizedString(R.string.error_no_external_app), Toast.LENGTH_SHORT).show()
                }
              },
              onPickPdfFromLibrary = pdfToolsViewModel::selectPdfFromLibrary,
              onSplitModeChange = pdfToolsViewModel::updateSplitMode,
              onSplitRangeChange = pdfToolsViewModel::updateSplitRangeSpec,
              onSplitChunkSizeChange = pdfToolsViewModel::updateSplitChunkSize,
              onSplitOutputNameChange = pdfToolsViewModel::updateSplitOutputName,
              onRunSplitPdf = {
                pdfToolsViewModel.runSplitPdf { homeViewModel.refreshSystemFolders() }
              },
              onToggleEmbeddedImage = pdfToolsViewModel::toggleEmbeddedImageSelection,
              onTogglePageRemoval = pdfToolsViewModel::togglePageRemovalSelection,
              onRunCleanPdf = {
                pdfToolsViewModel.runCleanImagesAndPages { homeViewModel.refreshSystemFolders() }
              },
              onCompressionLevelChange = pdfToolsViewModel::updateCompressionLevel,
              onRunCompressPdf = {
                pdfToolsViewModel.runCompressPdf { homeViewModel.refreshSystemFolders() }
              },
              onAddMergePdfs = {
                try {
                  pickMergePdfsLauncher.launch(arrayOf("application/pdf"))
                } catch (_: ActivityNotFoundException) {
                  Toast.makeText(this@MainActivity, localizedString(R.string.error_no_external_app), Toast.LENGTH_SHORT).show()
                }
              },
              onAddAllLibraryPdfsToMerge = {
                pdfToolsViewModel.addAllLibraryPdfsToMerge(uiState.recentDocuments)
              },
              onClearMergeItems = pdfToolsViewModel::clearMergeItems,
              onRemoveMergeItem = pdfToolsViewModel::removeMergeItem,
              onMoveMergeItem = pdfToolsViewModel::moveMergeItem,
              onMergeOutputNameChange = pdfToolsViewModel::updateMergeOutputName,
              onRunMergePdfs = {
                pdfToolsViewModel.runMergePdfs { homeViewModel.refreshSystemFolders() }
              },
              onSwitchToUnlockCurrentPdf = pdfToolsViewModel::switchToUnlockCurrentPdf,
              onUnlockPasswordChange = pdfToolsViewModel::updateUnlockPassword,
              onUnlockOutputNameChange = pdfToolsViewModel::updateUnlockOutputName,
              onRunUnlockPdf = {
                pdfToolsViewModel.runUnlockPdf { homeViewModel.refreshSystemFolders() }
              },
              onProtectPasswordChange = pdfToolsViewModel::updateProtectPassword,
              onProtectConfirmPasswordChange = pdfToolsViewModel::updateProtectConfirmPassword,
              onProtectDisallowCopyPrintChange = pdfToolsViewModel::updateProtectDisallowCopyPrint,
              onProtectOutputNameChange = pdfToolsViewModel::updateProtectOutputName,
              onRunProtectPdf = {
                pdfToolsViewModel.runProtectPdf { homeViewModel.refreshSystemFolders() }
              },
              onWatermarkModeChange = pdfToolsViewModel::updateWatermarkMode,
              onWatermarkTextChange = pdfToolsViewModel::updateWatermarkText,
              onWatermarkColorChange = pdfToolsViewModel::updateWatermarkColor,
              onWatermarkBoldChange = pdfToolsViewModel::updateWatermarkBold,
              onPickWatermarkImage = {
                try {
                  pickWatermarkImageLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                } catch (_: ActivityNotFoundException) {
                  Toast.makeText(this@MainActivity, localizedString(R.string.error_no_external_app), Toast.LENGTH_SHORT).show()
                }
              },
              onWatermarkOpacityChange = pdfToolsViewModel::updateWatermarkOpacity,
              onWatermarkScaleChange = pdfToolsViewModel::updateWatermarkScale,
              onWatermarkRotationChange = pdfToolsViewModel::updateWatermarkRotation,
              onWatermarkPositionChange = pdfToolsViewModel::updateWatermarkPosition,
              onWatermarkPageRangeChange = pdfToolsViewModel::updateWatermarkPageRange,
              onWatermarkOutputNameChange = pdfToolsViewModel::updateWatermarkOutputName,
              onRunApplyWatermark = {
                pdfToolsViewModel.runApplyWatermark { homeViewModel.refreshSystemFolders() }
              },
              onRotateOrganizePage = pdfToolsViewModel::rotateOrganizePage,
              onRotateAllOrganizePages = pdfToolsViewModel::rotateAllOrganizePages,
              onMoveOrganizePage = pdfToolsViewModel::moveOrganizePage,
              onToggleRemoveOrganizePage = pdfToolsViewModel::toggleRemoveOrganizePage,
              onResetOrganizePages = pdfToolsViewModel::resetOrganizePages,
              onOrganizeOutputNameChange = pdfToolsViewModel::updateOrganizeOutputName,
              onRunOrganizePdf = {
                pdfToolsViewModel.runOrganizePdf { homeViewModel.refreshSystemFolders() }
              },
              onOpenOutputDocument = { descriptor ->
                safeStartActivity(
                  DocumentViewerActivity.createLaunchIntent(this@MainActivity, descriptor)
                )
              },
              onSaveOutputCopy = { descriptor ->
                pendingSaveDescriptor = descriptor
                try {
                  saveToolOutputLauncher.launch(descriptor.displayName)
                } catch (_: ActivityNotFoundException) {
                  Toast.makeText(this@MainActivity, localizedString(R.string.error_no_external_app), Toast.LENGTH_SHORT).show()
                }
              }
            )
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingShareIntent(intent)
  }

  override fun onResume() {
    super.onResume()
    // Automatically scan for any newly created folders or downloaded documents on resume
    homeViewModel.refreshSystemFolders()
    homeViewModel.refreshInstallPermissionState()
  }
}
