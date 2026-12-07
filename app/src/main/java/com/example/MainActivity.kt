package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.configureAppCheck
import com.example.omr.OmrScannerViewModel
import com.example.omr.ScanUiState
import com.example.ui.screens.AnswerKeyScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.ScanSheetScreen
import com.example.ui.theme.OmrScannerTheme
import kotlinx.coroutines.launch
import java.io.File

enum class OmrTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SCAN("scan", R.string.nav_scan, Icons.Filled.DocumentScanner, Icons.Outlined.DocumentScanner),
    ANSWER_KEY("answer_key", R.string.nav_answer_key, Icons.Filled.Key, Icons.Outlined.Key),
    RESULT("result", R.string.nav_result, Icons.Filled.Assessment, Icons.Outlined.Assessment)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            OmrScannerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    OmrScannerApp()
                }
            }
        }
    }
}

@Composable
fun OmrScannerApp(
    viewModel: OmrScannerViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(OmrTab.SCAN) }
    var previousScanState by remember { mutableStateOf<ScanUiState>(ScanUiState.Idle) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val cameraDeniedMsg = stringResource(R.string.camera_permission_denied)
    val copiedMsg = stringResource(R.string.msg_result_copied)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onImageSelected(uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUri
        if (success && uri != null) {
            viewModel.onImageSelected(uri)
        }
    }

    fun launchCameraCapture() {
        val captureUri = createTempOmrUri(context)
        pendingCaptureUri = captureUri
        takePictureLauncher.launch(captureUri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(cameraDeniedMsg)
            }
        }
    }

    fun handleCameraClick() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Automatically open Result tab once a new scan completes
    LaunchedEffect(uiState.scanState) {
        if (previousScanState is ScanUiState.Scanning && uiState.scanState is ScanUiState.Scanned) {
            currentTab = OmrTab.RESULT
        }
        previousScanState = uiState.scanState
    }

    // Handle system back on secondary tabs
    BackHandler(enabled = currentTab != OmrTab.SCAN) {
        currentTab = OmrTab.SCAN
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        OmrTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        wrongCount = uiState.gradeResult?.wrongCount ?: 0,
                                        hasResult = uiState.gradeResult != null
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail {
                        OmrTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        wrongCount = uiState.gradeResult?.wrongCount ?: 0,
                                        hasResult = uiState.gradeResult != null
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                when (currentTab) {
                    OmrTab.SCAN -> ScanSheetScreen(
                        state = uiState,
                        onCaptureCameraClick = ::handleCameraClick,
                        onPickGalleryClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearImageClick = viewModel::clearSelectedImage,
                        onOpenAnswerKeyClick = { currentTab = OmrTab.ANSWER_KEY },
                        onTotalQuestionsChange = viewModel::setTotalQuestions,
                        onNegativeMarkingChange = viewModel::setNegativePerWrong,
                        onScanClick = viewModel::scanOmrSheet,
                        onViewResultClick = { currentTab = OmrTab.RESULT },
                        modifier = Modifier.weight(1f)
                    )

                    OmrTab.ANSWER_KEY -> AnswerKeyScreen(
                        state = uiState,
                        onAnswerKeyTextChange = viewModel::updateAnswerKeyText,
                        onSetSingleKey = viewModel::setAnswerKeyChoice,
                        onClearKey = viewModel::clearAnswerKey,
                        onTotalQuestionsChange = viewModel::setTotalQuestions,
                        onNegativeMarkingChange = viewModel::setNegativePerWrong,
                        modifier = Modifier.weight(1f)
                    )

                    OmrTab.RESULT -> ResultScreen(
                        result = uiState.gradeResult,
                        sheetNotes = uiState.sheetNotes,
                        onOverrideBubble = viewModel::overrideScannedBubble,
                        onCopyResult = { text ->
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("OMR Result", text))
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(copiedMsg)
                            }
                        },
                        onShareResult = { text ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, null))
                        },
                        onGoToScanClick = { currentTab = OmrTab.SCAN },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: OmrTab,
    selected: Boolean,
    wrongCount: Int,
    hasResult: Boolean
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == OmrTab.RESULT && hasResult && wrongCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(wrongCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = stringResource(tab.labelRes))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(tab.labelRes))
    }
}

private fun createTempOmrUri(context: Context): Uri {
    val capturesDir = File(context.cacheDir, "omr_captures").apply { mkdirs() }
    val photoFile = File(capturesDir, "omr_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        photoFile
    )
}
