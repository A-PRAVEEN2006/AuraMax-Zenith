package com.project1.auramax_zenith.ui

import android.graphics.Bitmap
import android.net.Uri
import android.content.Context
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.animation.core.*
import com.project1.auramax_zenith.analyzer.FaceLandmarkerHelper
import com.project1.auramax_zenith.analyzer.FaceAnalysisResult
import com.project1.auramax_zenith.ui.theme.DeepBlack
import com.project1.auramax_zenith.ui.theme.ElectricCyan
import com.project1.auramax_zenith.ui.theme.NeonPurple
import com.project1.auramax_zenith.viewmodel.AuraViewModel
import com.project1.auramax_zenith.viewmodel.Language
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import java.util.concurrent.Executors
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.drawscope.ContentDrawScope

val VibrantLime = Color(0xFFCCFF00)
val GlassWhite = Color(0x33FFFFFF)
val GlassBlack = Color(0xB3000000)

// ─────────────────────────────────────────────
// APP-LEVEL NAVIGATION
// ─────────────────────────────────────────────

enum class BottomTab { SCAN, TRANSFORM, HISTORY, RESULTS }
sealed class ScanScreen { object Home : ScanScreen(); object Camera : ScanScreen() }

@Composable
fun AuraMaxApp() {
    val viewModel: AuraViewModel = viewModel()
    var selectedTab by remember { mutableStateOf<BottomTab>(BottomTab.SCAN) }
    var scanScreen by remember { mutableStateOf<ScanScreen>(ScanScreen.Home) }
    val context = LocalContext.current
    val faceResults by viewModel.faceResults.collectAsState(null)
    val isScanning by viewModel.isScanning.collectAsState(false)
    val isHairstyleScanning by viewModel.isHairstyleScanning.collectAsState(false)
    val lang by viewModel.currentLanguage.collectAsState(Language.EN)
    var showExitDialog by remember { mutableStateOf<Boolean>(false) }

    // Handle Back Button
    BackHandler(enabled = true) {
        if (scanScreen == ScanScreen.Camera) {
            viewModel.clearError()
            scanScreen = ScanScreen.Home
        } else if (selectedTab != BottomTab.SCAN) {
            selectedTab = BottomTab.SCAN
        } else {
            showExitDialog = true
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(L10n.get("exit_title", lang), color = Color.White) },
            text = { Text(L10n.get("exit_msg", lang), color = Color.Gray) },
            confirmButton = {
                TextButton(onClick = { (context as? android.app.Activity)?.finish() }) {
                    Text(L10n.get("exit_confirm", lang), color = NeonPurple)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(L10n.get("exit_cancel", lang), color = Color.White)
                }
            },
            containerColor = Color(0xFF111111)
        )
    }
    // Auto-jump to Results tab when scan finishes
    LaunchedEffect(faceResults) {
        if (faceResults != null) selectedTab = BottomTab.RESULTS
    }

    var galleryStep by remember { mutableStateOf(1) }
    var triggerPick2 by remember { mutableStateOf(false) }
    val gender by viewModel.currentGender.collectAsState()

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val bmp = uriToBitmap(context, uri)
            if (bmp != null) {
                val currentGender = viewModel.currentGender.value
                if (currentGender == com.project1.auramax_zenith.viewmodel.Gender.FEMALE) {
                    viewModel.setFrontBitmap(bmp)
                    viewModel.initiateScan(context)
                } else {
                    if (galleryStep == 1) {
                        viewModel.setFrontBitmap(bmp)
                        galleryStep = 2
                        android.widget.Toast.makeText(context, L10n.get("position_side", lang), android.widget.Toast.LENGTH_LONG).show()
                        triggerPick2 = true 
                    } else {
                        viewModel.setSideBitmap(bmp)
                        viewModel.initiateScan(context)
                        galleryStep = 1 
                    }
                }
            }
        }
    }

    if (triggerPick2) {
        SideEffect {
            triggerPick2 = false
            galleryLauncher.launch("image/*")
        }
    }

    val loadingStatus by viewModel.loadingStatus.collectAsState(null)

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = DeepBlack,
            bottomBar = {
                AuraNavBar(
                    selected = selectedTab,
                    hasResults = faceResults != null,
                    lang = lang,
                    onSelect = { selectedTab = it }
                )
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                when (selectedTab) {
                    BottomTab.SCAN -> when (scanScreen) {
                        ScanScreen.Home -> HomeScreen(
                            viewModel = viewModel,
                            onOpenCamera = { scanScreen = ScanScreen.Camera },
                            onOpenGallery = { galleryLauncher.launch("image/*") }
                        )
                        ScanScreen.Camera -> CameraScreen(
                            viewModel = viewModel,
                            onBack = { viewModel.clearError(); scanScreen = ScanScreen.Home }
                        )
                    }
                    BottomTab.TRANSFORM -> TransformScreen(viewModel = viewModel)
                    BottomTab.HISTORY -> HistoryScreen(viewModel = viewModel)
                    BottomTab.RESULTS -> ResultsScreen(
                        viewModel = viewModel,
                        onRescan = {
                            viewModel.clearResults()
                            selectedTab = BottomTab.SCAN
                            scanScreen = ScanScreen.Home
                        }
                    )
                }
            }
        }

        // Overlay is now on top of everything without destroying navigation state
        if (isScanning || isHairstyleScanning) {
            AnalyzingOverlay(lang = lang, status = loadingStatus)
        }
    }
}

// ─────────────────────────────────────────────
// BOTTOM NAV BAR
// ─────────────────────────────────────────────

@Composable
fun AuraNavBar(selected: BottomTab, hasResults: Boolean, lang: Language, onSelect: (BottomTab) -> Unit) {
    Box(
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(GlassBlack)
            .border(1.dp, Brush.horizontalGradient(listOf(NeonPurple.copy(0.3f), ElectricCyan.copy(0.3f))), RoundedCornerShape(36.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Triple(BottomTab.SCAN, "⬡", L10n.get("scan", lang)),
                Triple(BottomTab.TRANSFORM, "✂", L10n.get("transform", lang)),
                Triple(BottomTab.HISTORY, "\uD83E\uDDE0", L10n.get("history", lang)),
                Triple(BottomTab.RESULTS, "◉", L10n.get("results", lang))
            )

            tabs.forEach { (tab, icon, label) ->
                val isSelected = selected == tab
                val color = if (isSelected) ElectricCyan else Color.White.copy(alpha = 0.4f)
                
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelect(tab) }
                        .padding(vertical = 8.dp, horizontal = 12.dp)
                        .scale(if (isSelected) 1.15f else 1.0f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = icon,
                        fontSize = 22.sp,
                        color = color,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                    if (isSelected) {
                        Spacer(Modifier.height(2.dp))
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(ElectricCyan))
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
// TRANSFORM SCREEN (HAIRSTYLE AI)
// ─────────────────────────────────────────────

data class HairstyleOption(val name: String, val emoji: String, val gradient: List<Color>)

val hairstyleOptions = listOf(
    HairstyleOption("Buzz Cut",      "💈", listOf(Color(0xFF1A1A1A), Color(0xFF3D3D3D))),
    HairstyleOption("French Crop",   "✂️", listOf(Color(0xFF0D1B2A), Color(0xFF1B4F72))),
    HairstyleOption("Textured Quiff","🔱", listOf(Color(0xFF1A0A2E), Color(0xFF6A1A9A))),
    HairstyleOption("Slick Back",    "🖤", listOf(Color(0xFF1A0A0A), Color(0xFF6A1A1A))),
    HairstyleOption("Crew Cut",      "⚡", listOf(Color(0xFF0A1A1A), Color(0xFF006666))),
    HairstyleOption("Undercut",      "🔥", listOf(Color(0xFF1A1A0A), Color(0xFF665500))),
    HairstyleOption("Caesar Cut",    "🏛", listOf(Color(0xFF0A0A1A), Color(0xFF2A2A6A))),
    HairstyleOption("Mid Fade",      "🎯", listOf(Color(0xFF001A0A), Color(0xFF006633))),
)

@Composable
fun TransformScreen(viewModel: AuraViewModel) {
    val context = LocalContext.current
    val lang by viewModel.currentLanguage.collectAsState()
    val hairstyleResult by viewModel.hairstyleResult.collectAsState()
    val isHairstyleScanning by viewModel.isHairstyleScanning.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    var selectedStyle by remember { mutableStateOf<HairstyleOption?>(null) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showPhotoOptions by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val bmp = uriToBitmap(context, uri)
            if (bmp != null && selectedStyle != null) {
                capturedBitmap = bmp
                viewModel.analyzeHairstyle(context, bmp, selectedStyle!!.name)
            }
        }
    }

    var showCamera by remember { mutableStateOf(false) }

    if (showCamera) {
        HairstyleCamera(
            onCapture = { bmp ->
                capturedBitmap = bmp
                showCamera = false
                selectedStyle?.let { viewModel.analyzeHairstyle(context, bmp, it.name) }
            },
            onBack = { showCamera = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(64.dp))

        // Header
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Text(
                text = "STYLE ARCHITECT", 
                color = Color.White, 
                fontSize = 32.sp, 
                fontWeight = FontWeight.Black, 
                letterSpacing = 4.sp
            )
            Text(
                text = "Neural hair synthesis & suitability analysis", 
                color = NeonPurple, 
                fontSize = 12.sp, 
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
        }

        Spacer(Modifier.height(32.dp))

        // Hairstyles section label
        Row(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NeonPurple.copy(0.1f))
                    .border(1.dp, NeonPurple.copy(0.3f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("✂", color = NeonPurple, fontSize = 20.sp)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text("NEURAL TEMPLATES", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                Text("AI-optimized for your face structure", color = Color.Gray, fontSize = 11.sp)
            }
        }

        Spacer(Modifier.height(20.dp))

        // Horizontal scroll style cards
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(hairstyleOptions) { style ->
                val isSelected = selectedStyle?.name == style.name
                Box(
                    modifier = Modifier
                        .size(width = 140.dp, height = 180.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF0F0F0F), Color(0xFF050505))))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) ElectricCyan else Color.White.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .clickable {
                            selectedStyle = style
                            viewModel.clearHairstyleResult()
                            showPhotoOptions = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(style.emoji, fontSize = 42.sp)
                        Spacer(Modifier.height(12.dp))
                        Text(style.name.uppercase(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, letterSpacing = 2.sp)
                        if (isSelected) {
                            Spacer(Modifier.height(8.dp))
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(ElectricCyan))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(32.dp))

        // Photo source options (Glass Cards)
        if (showPhotoOptions && selectedStyle != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Camera
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(80.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(GlassBlack)
                        .border(1.dp, ElectricCyan.copy(0.3f), RoundedCornerShape(20.dp))
                        .clickable { showCamera = true },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📷", fontSize = 24.sp)
                        Text("CAMERA", color = ElectricCyan, fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.sp)
                    }
                }
                // Gallery
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(80.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(GlassBlack)
                        .border(1.dp, NeonPurple.copy(0.3f), RoundedCornerShape(20.dp))
                        .clickable { galleryLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🖼️", fontSize = 24.sp)
                        Text("GALLERY", color = NeonPurple, fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.sp)
                    }
                }
            }
        } else {
            // Placeholder CTA
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(56.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF111111)).border(1.dp, Color(0xFF222222), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("SELECT A TEMPLATE TO BEGIN", color = Color.DarkGray, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }

        // Result glass card
        if (hairstyleResult != null) {
            val r = hairstyleResult!!
            Spacer(Modifier.height(32.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .let {
                        val score = r.suitabilityScore
                        val tierKey = when {
                            score >= 8.5f -> "tier_god"
                            score >= 7.2f -> "tier_high"
                            score >= 6.0f -> "tier_mid"
                            score >= 5.0f -> "tier_average"
                            else -> "tier_poor"
                        }
                        it
                    }
                    .clip(RoundedCornerShape(32.dp))
                    .background(GlassBlack)
                    .border(1.dp, Brush.verticalGradient(listOf(GlassWhite, Color.Transparent)), RoundedCornerShape(32.dp))
                    .border(1.dp, ElectricCyan.copy(0.2f), RoundedCornerShape(32.dp))
                    .padding(24.dp)
            ) {
                Column {
                    if (r.generatedImageBase64 != null) {
                        val decodedBitmap = remember(r.generatedImageBase64) {
                            try {
                                val decodedBytes = android.util.Base64.decode(r.generatedImageBase64, android.util.Base64.DEFAULT)
                                android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                            } catch (e: Exception) { null }
                        }
                        if (decodedBitmap != null) {
                            androidx.compose.foundation.Image(
                                bitmap = decodedBitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(24.dp))
                                    .border(1.dp, ElectricCyan.copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                            Spacer(Modifier.height(24.dp))
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Column {
                            Text("SUITABILITY", color = NeonPurple, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                            Text(String.format("%.1f", r.suitabilityScore), color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Black)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("FACE SHAPE", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                            Text(r.faceShape.uppercase(), color = ElectricCyan, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color(0xFF222222))) {
                        Box(modifier = Modifier.fillMaxWidth(r.suitabilityScore / 10f).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(NeonPurple, ElectricCyan))))
                    }

                    Spacer(Modifier.height(24.dp))
                    Text("SYNTHESIS VERDICT", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(r.verdict, color = Color(0xFFEEEEEE), fontSize = 14.sp, lineHeight = 21.sp)

                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = { viewModel.clearHairstyleResult() },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1A1A)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("TRY NEW ARCHETYPE", color = ElectricCyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(120.dp))
    }
}

// ─────────────────────────────────────────────
// HAIRSTYLE CAMERA (inline capture)
// ─────────────────────────────────────────────

@Composable
fun HairstyleCamera(onCapture: (Bitmap) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                val pv = PreviewView(ctx); previewViewRef = pv
                val ex = Executors.newSingleThreadExecutor()
                cameraProviderFuture.addListener({
                    val cp = cameraProviderFuture.get()
                    val prev = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                    try { cp.unbindAll(); cp.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, prev) }
                    catch (e: Exception) { Log.e("HairstyleCamera", "Bind failed", e) }
                }, ContextCompat.getMainExecutor(ctx)); pv
            },
            modifier = Modifier.fillMaxSize()
        )

        // Back
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(top = 40.dp, start = 8.dp)) {
            Text("← Back", color = Color.White, fontWeight = FontWeight.Bold)
        }

        // Capture button
        Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 52.dp)) {
            Button(
                onClick = { previewViewRef?.bitmap?.let(onCapture) },
                modifier = Modifier.size(width = 200.dp, height = 58.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                shape = RoundedCornerShape(30.dp)
            ) { Text("CAPTURE", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = 2.sp) }
        }
    }
}

// ─────────────────────────────────────────────
// CAMERA SCREEN (Face Scan)
// ─────────────────────────────────────────────
@Composable
fun CameraScreen(viewModel: AuraViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val lang by viewModel.currentLanguage.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val errorMessage by viewModel.errorMessage.collectAsState()
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var landmarkerResultCache by remember { mutableStateOf<com.project1.auramax_zenith.analyzer.FaceLandmarkerHelper.ResultBundle?>(null) }
    
    // Step 1: Front Photo. Step 2: Side Photo.
    var captureStep by remember { mutableStateOf<Int>(1) }

    val faceLandmarkerHelper = remember {
        FaceLandmarkerHelper(context = context,
            faceLandmarkerListener = object : com.project1.auramax_zenith.analyzer.FaceLandmarkerHelper.LandmarkerListener {
                override fun onError(error: String) { Log.e("CameraScreen", error) }
                override fun onResults(resultBundle: com.project1.auramax_zenith.analyzer.FaceLandmarkerHelper.ResultBundle) {
                    landmarkerResultCache = resultBundle
                    resultBundle.results.faceLandmarks().firstOrNull()?.let { viewModel.updateLandmarks(it) }
                }
            })
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    LaunchedEffect(lensFacing, previewViewRef) {
        val pv = previewViewRef ?: return@LaunchedEffect
        cameraProviderFuture.addListener({
            val cp = cameraProviderFuture.get()
            val prev = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
            val isFront = lensFacing == CameraSelector.LENS_FACING_FRONT
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build().also {
                    it.setAnalyzer(analysisExecutor) { proxy ->
                        faceLandmarkerHelper.detectLiveStream(proxy, isFront)
                    }
                }
            try {
                cp.unbindAll()
                cp.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.Builder().requireLensFacing(lensFacing).build(),
                    prev,
                    analysis
                )
            } catch (e: Exception) {
                Log.e("CameraScreen", "Bind failed", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).also { previewViewRef = it }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Landmark dots
        Canvas(modifier = Modifier.fillMaxSize()) {
            val isFront = lensFacing == CameraSelector.LENS_FACING_FRONT
            landmarkerResultCache?.results?.faceLandmarks()?.firstOrNull()?.forEach { lm ->
                val x = if (isFront) (1f - lm.x()) * size.width else lm.x() * size.width
                drawCircle(color = ElectricCyan.copy(alpha = 0.7f), radius = 2.5f, center = Offset(x, lm.y() * size.height))
            }
        }

        // Viewfinder bracket overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val l = w * 0.12f; val t = h * 0.09f; val r = w * 0.88f; val b = h * 0.62f
            val cl = 48.dp.toPx(); val sw = 3.dp.toPx(); val c = ElectricCyan.copy(alpha = 0.9f)
            drawLine(c, Offset(l, t + cl), Offset(l, t), sw, StrokeCap.Round)
            drawLine(c, Offset(l, t), Offset(l + cl, t), sw, StrokeCap.Round)
            drawLine(c, Offset(r - cl, t), Offset(r, t), sw, StrokeCap.Round)
            drawLine(c, Offset(r, t), Offset(r, t + cl), sw, StrokeCap.Round)
            drawLine(c, Offset(l, b - cl), Offset(l, b), sw, StrokeCap.Round)
            drawLine(c, Offset(l, b), Offset(l + cl, b), sw, StrokeCap.Round)
            drawLine(c, Offset(r - cl, b), Offset(r, b), sw, StrokeCap.Round)
            drawLine(c, Offset(r, b), Offset(r, b - cl), sw, StrokeCap.Round)
        }

        // Top gradient bar
        Box(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).background(Brush.verticalGradient(listOf(Color.Black.copy(0.65f), Color.Transparent))).padding(horizontal = 16.dp).padding(top = 40.dp, bottom = 24.dp)) {
            TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) { Text("← Back", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
            Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (captureStep == 1) L10n.get("position_front", lang) else L10n.get("position_side", lang), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(if (captureStep == 1) L10n.get("look_straight", lang) else L10n.get("turn_90", lang), color = Color.White.copy(0.6f), fontSize = 12.sp)
            }
            IconButton(
                onClick = { lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) CameraSelector.LENS_FACING_BACK else CameraSelector.LENS_FACING_FRONT },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Text("🔄", fontSize = 24.sp)
            }
        }
        // Error
        if (errorMessage != null) Card(modifier = Modifier.align(Alignment.TopCenter).padding(top = 110.dp, start = 20.dp, end = 20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xEE1A0000)), shape = RoundedCornerShape(12.dp)) {
            Text(errorMessage!!, color = Color(0xFFFF6B6B), fontSize = 13.sp, modifier = Modifier.padding(14.dp), lineHeight = 18.sp)
        }

        // Bottom scan button
        Box(modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.85f)))).padding(bottom = 48.dp, top = 20.dp), contentAlignment = Alignment.Center) {
            Button(
                onClick = { 
                    previewViewRef?.bitmap?.let { bmp -> 
                        val currentGender = viewModel.currentGender.value
                        if (currentGender == com.project1.auramax_zenith.viewmodel.Gender.FEMALE) {
                            viewModel.setFrontBitmap(bmp)
                            viewModel.initiateScan(context)
                        } else {
                            if (captureStep == 1) {
                                viewModel.setFrontBitmap(bmp)
                                captureStep = 2
                            } else {
                                viewModel.setSideBitmap(bmp)
                                viewModel.initiateScan(context)
                            }
                        }
                    } 
                },
                modifier = Modifier.size(width = 240.dp, height = 60.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                shape = RoundedCornerShape(30.dp), elevation = ButtonDefaults.buttonElevation(8.dp)
            ) { 
                Text(
                    if (captureStep == 1) L10n.get("scan_button_front", lang) 
                    else L10n.get("scan_button_side", lang),
                    color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = 1.sp
                ) 
            }
        }
    }
}

@Composable
fun AnalyzingOverlay(lang: Language, status: String? = null) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.85f)), contentAlignment = Alignment.Center) {
        Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            // Far Left Animation
            Box(modifier = Modifier.weight(0.4f), contentAlignment = Alignment.Center) {
                val infiniteTransition = rememberInfiniteTransition(label = "scan")
                val rotation by infiniteTransition.animateFloat(
                    initialValue = 0f, targetValue = 360f,
                    animationSpec = infiniteRepeatable(animation = tween(2000, easing = LinearEasing)), label = "rot"
                )
                Box(modifier = Modifier.size(150.dp).rotate(rotation).border(2.dp, Brush.sweepGradient(listOf(NeonPurple, ElectricCyan, NeonPurple)), CircleShape))
                Text("ANALYZING", color = ElectricCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            }
            // Right Side status
            Column(modifier = Modifier.weight(0.6f).padding(32.dp)) {
                Text("FACIAL STRUCTURE", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                Text(status?.uppercase() ?: "NEURAL SCAN IN PROGRESS", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Spacer(Modifier.height(24.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = NeonPurple, trackColor = Color(0xFF222222))
            }
        }
    }
}

// ─────────────────────────────────────────────
// SCANNING SCREEN
// ─────────────────────────────────────────────

@Composable
fun ScanningScreen(label: String = "ANALYZING") {
    val infiniteTransition = rememberInfiniteTransition(label = "scan")
    val rotate by infiniteTransition.animateFloat(0f, 360f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "r")
    val pulse by infiniteTransition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(900, easing = EaseInOut), RepeatMode.Reverse), label = "p")

    Box(modifier = Modifier.fillMaxSize().background(DeepBlack), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
                Box(modifier = Modifier.size(120.dp).rotate(rotate)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(brush = Brush.sweepGradient(listOf(NeonPurple, ElectricCyan, Color.Transparent)), startAngle = 0f, sweepAngle = 270f, useCenter = false, style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
                Text("AI", color = Color.White.copy(alpha = pulse), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(32.dp))
            Text(label, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
            Spacer(Modifier.height(8.dp))
            Text("Powered by NVIDIA AI", color = NeonPurple.copy(0.8f), fontSize = 12.sp)
        }
    }
}

// ─────────────────────────────────────────────
// RESULTS SCREEN
// ─────────────────────────────────────────────

@Composable
fun ResultsScreen(viewModel: AuraViewModel, onRescan: () -> Unit) {
    val results by viewModel.faceResults.collectAsState(null)
    val lang by viewModel.currentLanguage.collectAsState(Language.EN)
    var selectedResultTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        L10n.get("tab_metrics", lang),
        L10n.get("tab_insights", lang),
        L10n.get("tab_card", lang)
    )

    if (results == null) {
        Box(modifier = Modifier.fillMaxSize().background(DeepBlack), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("◉", fontSize = 48.sp, color = Color(0xFF333333))
                Spacer(Modifier.height(16.dp))
                Text("No results yet", color = Color.Gray, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Text("Go to Scan tab to analyze your face", color = Color(0xFF555555), fontSize = 13.sp)
            }
        }
        return
    }

    val r = results!!
    val photo = viewModel.frontBitmap
    val tier = when {
        r.overallScore >= 8.8f -> L10n.get("tier_god", lang)
        r.overallScore >= 7.8f -> L10n.get("tier_high", lang)
        else -> L10n.get("tier_average", lang)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(DeepBlack),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(64.dp))

        // Header
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.Start) {
            Text(
                text = "DIAGNOSTIC CORE", 
                color = Color.White, 
                fontSize = 32.sp, 
                fontWeight = FontWeight.Black, 
                letterSpacing = 4.sp
            )
            Text(
                text = "Advanced neural facial mapping results", 
                color = VibrantLime, 
                fontSize = 12.sp, 
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
        }

        Spacer(Modifier.height(24.dp))

        // Custom TabRow with Theme Colors
        TabRow(
            selectedTabIndex = selectedResultTab,
            containerColor = Color.Transparent,
            contentColor = ElectricCyan,
            indicator = { tabPositions ->
                TabRowDefaults.Indicator(
                    Modifier.tabIndicatorOffset(tabPositions[selectedResultTab]),
                    color = ElectricCyan
                )
            },
            divider = {},
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedResultTab == index,
                    onClick = { selectedResultTab = index },
                    unselectedContentColor = Color.Gray,
                    text = { Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedResultTab) {
                0 -> { // METRICS TAB
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Spatial Glass Card
                        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 60.dp)
                                    .clip(RoundedCornerShape(32.dp))
                                    .background(GlassBlack)
                                    .border(1.dp, Brush.verticalGradient(listOf(GlassWhite, Color.Transparent)), RoundedCornerShape(32.dp))
                                    .border(2.dp, Brush.linearGradient(listOf(NeonPurple.copy(0.5f), ElectricCyan.copy(0.5f))), RoundedCornerShape(32.dp))
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Spacer(Modifier.height(50.dp))
                                
                                val isFemale = viewModel.currentGender.value == com.project1.auramax_zenith.viewmodel.Gender.FEMALE
                                val metrics = if (isFemale) {
                                    listOf(
                                        Triple(L10n.get("overall", lang), r.overallScore, VibrantLime),
                                        Triple(L10n.get("potential", lang), r.potentialScore, ElectricCyan),
                                        Triple(L10n.get("beauty", lang), r.beautyScore, NeonPurple),
                                        Triple(L10n.get("hair_quality", lang), r.hairQualityScore, ElectricCyan),
                                        Triple(L10n.get("skin_quality", lang), r.skinQualityScore, VibrantLime),
                                        Triple(L10n.get("jawline", lang), r.jawlineScore, ElectricCyan),
                                        Triple(L10n.get("cheekbones", lang), r.cheekbonesScore, NeonPurple)
                                    )
                                } else {
                                    listOf(
                                        Triple(L10n.get("overall", lang), r.overallScore, VibrantLime),
                                        Triple(L10n.get("potential", lang), r.potentialScore, ElectricCyan),
                                        Triple(L10n.get("masculinity", lang), r.masculinityScore, NeonPurple),
                                        Triple(L10n.get("hair_quality", lang), r.hairQualityScore, ElectricCyan),
                                        Triple(L10n.get("skin_quality", lang), r.skinQualityScore, VibrantLime),
                                        Triple(L10n.get("jawline", lang), r.jawlineScore, ElectricCyan),
                                        Triple(L10n.get("cheekbones", lang), r.cheekbonesScore, NeonPurple)
                                    )
                                }

                                Column {
                                    for (i in metrics.indices step 2) {
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            MetricItem(metrics[i].first, metrics[i].second, metrics[i].third, Modifier.weight(1f))
                                            Spacer(Modifier.width(20.dp))
                                            if (i + 1 < metrics.size) {
                                                MetricItem(metrics[i+1].first, metrics[i+1].second, metrics[i+1].third, Modifier.weight(1f))
                                            } else {
                                                // Handle odd number of items
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                        Spacer(Modifier.height(24.dp))
                                    }
                                }
                                
                                Spacer(Modifier.height(16.dp))
                                
                                Button(
                                    onClick = onRescan, 
                                    modifier = Modifier.fillMaxWidth().height(56.dp), 
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1A1A)), 
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(L10n.get("scan_again", lang).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                                }
                            }

                            // Overlapping Photo Bubble
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black)
                                    .border(4.dp, ElectricCyan, CircleShape)
                                    .shadow(12.dp, CircleShape)
                            ) {
                                if (photo != null) {
                                    Image(bitmap = photo.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                } else {
                                    Box(Modifier.fillMaxSize().background(Color.DarkGray))
                                }
                            }
                        }
                        Spacer(Modifier.height(32.dp))
                    }
                }

                1 -> { // INSIGHTS TAB
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp)
                    ) {
                        r.adviceMap.forEach { (category, tips) ->
                            if (tips.isNotEmpty()) {
                                val isStrength = category.equals("Strengths", ignoreCase = true)
                                val isImprovement = category.equals("Improvements", ignoreCase = true)
                                
                                val cardColor = when {
                                    isStrength -> VibrantLime.copy(alpha = 0.1f)
                                    isImprovement -> Color(0xFFFF4500).copy(alpha = 0.1f)
                                    else -> GlassWhite.copy(alpha = 0.05f)
                                }
                                val borderColor = when {
                                    isStrength -> VibrantLime.copy(alpha = 0.4f)
                                    isImprovement -> Color(0xFFFF4500).copy(alpha = 0.4f)
                                    else -> ElectricCyan.copy(alpha = 0.2f)
                                }
                                val titleColor = when {
                                    isStrength -> VibrantLime
                                    isImprovement -> Color(0xFFFF7F50)
                                    else -> ElectricCyan
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(cardColor)
                                        .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                                        .padding(20.dp)
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            val icon = when {
                                                isStrength -> "✨"
                                                isImprovement -> "⚠️"
                                                category.contains("Hair", ignoreCase = true) -> "✂️"
                                                category.contains("Skin", ignoreCase = true) -> "🧼"
                                                else -> "🔍"
                                            }
                                            Text(icon, fontSize = 20.sp)
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = category.uppercase(), 
                                                color = titleColor, 
                                                fontSize = 15.sp, 
                                                fontWeight = FontWeight.Black, 
                                                letterSpacing = 1.5.sp
                                            )
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        tips.forEach { tip ->
                                            Row(modifier = Modifier.padding(bottom = 10.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = 8.dp, end = 12.dp)
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(titleColor)
                                                )
                                                Text(tip, color = Color(0xFFDDDDDD), fontSize = 14.sp, lineHeight = 22.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(40.dp))
                    }
                }

                2 -> { // CARD PREVIEW & SHARE TAB
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val context = LocalContext.current
                        var cardBitmap by remember { mutableStateOf<Bitmap?>(null) }
                        
                        LaunchedEffect(r, photo) {
                            cardBitmap = generateGodTierCardBitmap(context, r, lang, photo)
                        }

                        if (cardBitmap != null) {
                            Image(
                                bitmap = cardBitmap!!.asImageBitmap(),
                                contentDescription = "Rank Card Preview",
                                modifier = Modifier
                                    .fillMaxWidth(0.9f)
                                    .aspectRatio(800f / 1200f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, ElectricCyan.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                                    .shadow(20.dp, RoundedCornerShape(16.dp))
                            )
                        } else {
                            Box(Modifier.height(400.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = ElectricCyan)
                            }
                        }

                        Spacer(Modifier.height(32.dp))

                        Button(
                            onClick = {
                                cardBitmap?.let { bmp ->
                                    viewModel.viewModelScope.launch {
                                        try {
                                            val cachePath = File(context.cacheDir, "shared_images")
                                            cachePath.mkdirs()
                                            val file = File(cachePath, "auramax_card.png")
                                            FileOutputStream(file).use { out ->
                                                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                                            }
                                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(android.content.Intent.createChooser(intent, L10n.get("share_card", lang)))
                                        } catch (e: Exception) { Log.e("Results", "Share failed", e) }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("SHARE RANK CARD", color = Color.Black, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                        }

                        Spacer(Modifier.height(16.dp))

                        OutlinedButton(
                            onClick = {
                                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, String.format(L10n.get("share_text", lang), r.overallScore, tier))
                                }
                                context.startActivity(android.content.Intent.createChooser(intent, null))
                            },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(2.dp, NeonPurple)
                        ) {
                            Text(L10n.get("share_res", lang), color = NeonPurple, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
// CARD GENERATION (LEGACY COMPATIBILITY)
// ─────────────────────────────────────────────

fun generateGodTierCardBitmap(
    context: android.content.Context,
    r: FaceAnalysisResult,
    lang: Language,
    photo: Bitmap?
): Bitmap {
    val width = 800
    val height = 1200
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    
    // Draw Background
    paint.color = android.graphics.Color.BLACK
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    
    // Gradient Border
    val gradient = android.graphics.LinearGradient(
        0f, 0f, width.toFloat(), height.toFloat(),
        android.graphics.Color.parseColor("#8A2BE2"), // NeonPurple
        android.graphics.Color.parseColor("#00FFFF"), // ElectricCyan
        android.graphics.Shader.TileMode.CLAMP
    )
    paint.shader = gradient
    paint.style = android.graphics.Paint.Style.STROKE
    paint.strokeWidth = 20f
    canvas.drawRoundRect(20f, 20f, width - 20f, height - 20f, 60f, 60f, paint)
    
    paint.shader = null
    paint.style = android.graphics.Paint.Style.FILL
    
    // Text Branding
    paint.color = android.graphics.Color.WHITE
    paint.textSize = 60f
    paint.textAlign = android.graphics.Paint.Align.CENTER
    paint.isFakeBoldText = true
    paint.letterSpacing = 0.2f
    canvas.drawText("AURAMAX", (width / 2).toFloat(), 120f, paint)
    
    paint.color = android.graphics.Color.parseColor("#00FFFF")
    paint.textSize = 24f
    paint.letterSpacing = 0.4f
    canvas.drawText("ZENITH", (width / 2).toFloat(), 160f, paint)
    
    // Photo
    val photoSize = 400
    val photoLeft = (width - photoSize) / 2
    val photoTop = 220
    if (photo != null) {
        val roundedPhoto = Bitmap.createBitmap(photoSize, photoSize, Bitmap.Config.ARGB_8888)
        val photoCanvas = android.graphics.Canvas(roundedPhoto)
        val photoPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        photoCanvas.drawCircle((photoSize / 2).toFloat(), (photoSize / 2).toFloat(), (photoSize / 2).toFloat(), photoPaint)
        photoPaint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)

        val srcRect = android.graphics.Rect(0, 0, photo.width, photo.height)
        val destRect = android.graphics.Rect(0, 0, photoSize, photoSize)
        photoCanvas.drawBitmap(photo, srcRect, destRect, photoPaint)

        canvas.drawBitmap(roundedPhoto, photoLeft.toFloat(), photoTop.toFloat(), null)
    } else {
        paint.color = android.graphics.Color.parseColor("#161618")
        canvas.drawCircle((width / 2).toFloat(), (photoTop + photoSize / 2).toFloat(), (photoSize / 2).toFloat(), paint)
        paint.color = android.graphics.Color.parseColor("#00FFFF")
        paint.textSize = 72f
        paint.textAlign = android.graphics.Paint.Align.CENTER
        canvas.drawText("ZEN", (width / 2).toFloat(), (photoTop + photoSize / 2 + 24).toFloat(), paint)
    }
    
    // Tier Badge
    paint.color = android.graphics.Color.parseColor("#8A2BE2")
    val tier = when {
        r.overallScore >= 8.8f -> L10n.get("tier_god", lang)
        r.overallScore >= 7.8f -> L10n.get("tier_high", lang)
        else -> L10n.get("tier_average", lang)
    }
    val badgeWidth = paint.measureText(tier) + 60
    canvas.drawRoundRect(
        (width / 2) - (badgeWidth / 2), 
        (photoTop + photoSize - 30).toFloat(), 
        (width / 2) + (badgeWidth / 2), 
        (photoTop + photoSize + 30).toFloat(), 
        20f, 20f, paint
    )
    paint.color = android.graphics.Color.WHITE
    paint.textSize = 30f
    canvas.drawText(tier, (width / 2).toFloat(), (photoTop + photoSize + 10).toFloat(), paint)
    
    // Overall Score Text
    paint.textSize = 96f
    paint.isFakeBoldText = true
    paint.color = android.graphics.Color.WHITE
    canvas.drawText(String.format("%.1f", r.overallScore), (width / 2).toFloat(), 740f, paint)
    
    paint.textSize = 28f
    paint.color = android.graphics.Color.parseColor("#00FFFF")
    canvas.drawText("OVERALL AURA", (width / 2).toFloat(), 785f, paint)

    // 2-Column Metrics Grid
    val isFemale = r.beautyScore > r.masculinityScore
    val metrics = if (isFemale) {
        listOf(
            L10n.get("potential", lang) to r.potentialScore,
            L10n.get("beauty", lang) to r.beautyScore,
            L10n.get("skin_quality", lang) to r.skinQualityScore,
            L10n.get("hair_quality", lang) to r.hairQualityScore,
            L10n.get("jawline", lang) to r.jawlineScore,
            L10n.get("cheekbones", lang) to r.cheekbonesScore
        )
    } else {
        listOf(
            L10n.get("potential", lang) to r.potentialScore,
            L10n.get("masculinity", lang) to r.masculinityScore,
            L10n.get("skin_quality", lang) to r.skinQualityScore,
            L10n.get("hair_quality", lang) to r.hairQualityScore,
            L10n.get("jawline", lang) to r.jawlineScore,
            L10n.get("cheekbones", lang) to r.cheekbonesScore
        )
    }
    
    paint.textAlign = android.graphics.Paint.Align.LEFT
    val startY = 850f
    val rowHeight = 95f
    val colWidth = 360f
    val leftPadding = 70f
    val barWidth = 280f

    metrics.forEachIndexed { i, (label, score) ->
        val row = i / 2
        val col = i % 2
        val x = leftPadding + (col * colWidth)
        val y = startY + (row * rowHeight)
        
        // Label
        paint.textSize = 22f
        paint.color = android.graphics.Color.GRAY
        canvas.drawText(label.uppercase(), x, y, paint)
        
        // Score
        paint.textSize = 34f
        paint.color = android.graphics.Color.WHITE
        canvas.drawText(String.format("%.1f", score), x, y + 40f, paint)
        
        // Mini Bar
        val barY = y + 56f
        paint.color = android.graphics.Color.parseColor("#222222")
        canvas.drawRect(x, barY, x + barWidth, barY + 10f, paint)
        
        paint.color = if (i % 2 == 0) android.graphics.Color.parseColor("#CCFF00") else android.graphics.Color.parseColor("#8A2BE2")
        canvas.drawRect(x, barY, x + (barWidth * (score / 10f).coerceIn(0f, 1f)), barY + 10f, paint)
    }

    // Bottom Branding
    paint.textAlign = android.graphics.Paint.Align.CENTER
    paint.color = android.graphics.Color.GRAY
    paint.textSize = 20f
    canvas.drawText("AURA-MAX ZENITH • AI FACIAL ANALYSIS", (width / 2).toFloat(), 1165f, paint)
    
    return bitmap
}

@Composable
fun GodTierCard(
    r: FaceAnalysisResult,
    tier: String,
    lang: Language,
    photo: Bitmap?,
    graphicsLayer: Any? = null // Ignored in compatibility mode
) {
    // This is now purely for visual feedback in-app if needed
    // But since we use generateGodTierCardBitmap for sharing, 
    // we can keep this simple or even remove it.
    Box(modifier = Modifier.size(0.dp)) 
}

// ─────────────────────────────────────────────
// SHARED COMPONENTS
// ─────────────────────────────────────────────

@Composable
fun ScoreRow(label: String, score: Float, barColor: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color(0xFFCCCCCC), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(String.format("%.1f", score), color = barColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF2A2A2A))) {
            Box(modifier = Modifier.fillMaxWidth(score / 10f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Brush.horizontalGradient(listOf(barColor.copy(0.7f), barColor))))
        }
    }
}

@Composable
fun MetricItem(label: String, score: Float, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(4.dp))
        Text(String.format("%.1f", score), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color(0xFF222222))) {
            Box(modifier = Modifier.fillMaxWidth(score / 10f).fillMaxHeight().clip(CircleShape).background(color))
        }
    }
}


// ─────────────────────────────────────────────
// HELPERS
// ─────────────────────────────────────────────

fun uriToBitmap(context: Context, uri: Uri): Bitmap? = try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE; decoder.isMutableRequired = true
        }
    } else {
        @Suppress("DEPRECATION") MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }
} catch (e: Exception) { Log.e("uriToBitmap", "Failed", e); null }
