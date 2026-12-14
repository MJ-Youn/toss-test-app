package kr.co.ymtech.tosstest.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Rect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kr.co.ymtech.tosstest.audio.AudioTestManager
import kr.co.ymtech.tosstest.face.FaceEmbedder
import kr.co.ymtech.tosstest.face.FaceMatchResult
import kr.co.ymtech.tosstest.face.FaceRepository
import kr.co.ymtech.tosstest.face.RegisteredFace
import kr.co.ymtech.tosstest.ui.theme.TossBlue
import kr.co.ymtech.tosstest.ui.theme.TossBlueLight
import kr.co.ymtech.tosstest.ui.theme.TossBorder
import kr.co.ymtech.tosstest.ui.theme.TossDark
import kr.co.ymtech.tosstest.ui.theme.TossGray500
import kr.co.ymtech.tosstest.ui.theme.TossGreen
import kr.co.ymtech.tosstest.ui.theme.TossRed
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/**
 * 전면 카메라 동작 확인 및 안면인식 등록/구별 테스트 화면
 *
 * @author 윤명준 (MJ Yune)
 */
@Composable
fun FaceRecognitionScreen(
    faceRepository: FaceRepository,
    audioManager: AudioTestManager
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var registeredFaces by remember { mutableStateOf<List<RegisteredFace>>(faceRepository.getAllFaces()) }
    var latestEmbedding by remember { mutableStateOf<FloatArray?>(null) }
    var latestBox by remember { mutableStateOf<Rect?>(null) }
    var frameWidth by remember { mutableStateOf(1) }
    var frameHeight by remember { mutableStateOf(1) }
    var matchResult by remember { mutableStateOf<FaceMatchResult?>(null) }
    var threshold by remember { mutableFloatStateOf(0.82f) }
    var showRegisterDialog by remember { mutableStateOf(false) }
    var inputName by remember { mutableStateOf("") }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var lastBeepTime by remember { mutableStateOf(0L) }

    val faceDetector = remember {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .build()
        FaceDetection.getClient(options)
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            faceDetector.close()
            analysisExecutor.shutdown()
        }
    }

    if (!hasCameraPermission) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Face, contentDescription = null, tint = TossBlue, modifier = Modifier.padding(8.dp))
            Text("전면 카메라 및 안면인식 테스트를 위해 카메라 권한이 필요합니다.", style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TossBlue)
            ) {
                Text("카메라 권한 허용하기", maxLines = 1, softWrap = false)
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 전면 카메라 프리뷰 + 얼굴 바운딩 박스 오버레이
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Black),
                border = BorderStroke(1.dp, TossBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val previewView = PreviewView(ctx).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                try {
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }

                                    val analysis = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()

                                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                        val rotation = imageProxy.imageInfo.rotationDegrees
                                        val rawBitmap = imageProxy.toBitmap()
                                        val rotatedBitmap = rotateBitmapIfNeeded(rawBitmap, rotation)
                                        if (rotatedBitmap != rawBitmap) rawBitmap.recycle()

                                        val inputImage = InputImage.fromBitmap(rotatedBitmap, 0)
                                        faceDetector.process(inputImage)
                                            .addOnSuccessListener { faces ->
                                                val primaryFace = faces.maxByOrNull {
                                                    it.boundingBox.width() * it.boundingBox.height()
                                                }
                                                if (primaryFace != null) {
                                                    val emb = FaceEmbedder.extractEmbedding(rotatedBitmap, primaryFace)
                                                    frameWidth = rotatedBitmap.width
                                                    frameHeight = rotatedBitmap.height
                                                    latestBox = primaryFace.boundingBox
                                                    latestEmbedding = emb

                                                    if (emb != null) {
                                                        val match = faceRepository.findBestMatch(emb, threshold)
                                                        matchResult = match
                                                        val now = System.currentTimeMillis()
                                                        if (match?.isRecognized == true && now - lastBeepTime > 3000L) {
                                                            lastBeepTime = now
                                                            audioManager.playBeep(isSuccess = true)
                                                        }
                                                    }
                                                } else {
                                                    latestBox = null
                                                    latestEmbedding = null
                                                    matchResult = null
                                                }
                                            }
                                            .addOnCompleteListener {
                                                rotatedBitmap.recycle()
                                                imageProxy.close()
                                            }
                                    }

                                    val frontSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                                    val selector = if (cameraProvider.hasCamera(frontSelector)) {
                                        frontSelector
                                    } else {
                                        cameraError = "전면 카메라를 찾지 못해 기본 카메라로 연결했습니다."
                                        CameraSelector.DEFAULT_BACK_CAMERA
                                    }

                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                                } catch (e: Exception) {
                                    cameraError = "카메라 초기화 실패: ${e.message}"
                                }
                            }, ContextCompat.getMainExecutor(ctx))

                            previewView
                        }
                    )

                    val box = latestBox
                    if (box != null) {
                        val boxColor = when {
                            matchResult?.isRecognized == true -> Color(0xFF00E676)
                            registeredFaces.isEmpty() -> Color(0xFF40C4FF)
                            else -> Color(0xFFFF5252)
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val scaleX = size.width / frameWidth.toFloat().coerceAtLeast(1f)
                            val scaleY = size.height / frameHeight.toFloat().coerceAtLeast(1f)
                            val mirroredLeft = size.width - (box.right * scaleX)
                            drawRect(
                                color = boxColor,
                                topLeft = Offset(mirroredLeft, box.top * scaleY),
                                size = Size(box.width() * scaleX, box.height() * scaleY),
                                style = Stroke(width = 5f)
                            )
                        }
                    }
                }
            }
        }

        if (cameraError != null) {
            item {
                Text(cameraError ?: "", color = TossRed, style = MaterialTheme.typography.bodySmall)
            }
        }

        // 2. 실시간 인식 결과 및 등록 버튼
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, TossBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    val resultText = when {
                        latestBox == null -> "카메라 정면에 얼굴을 비춰주세요."
                        registeredFaces.isEmpty() -> "얼굴이 검출되었습니다. 아래 버튼으로 등록해 주세요."
                        matchResult?.isRecognized == true -> {
                            val pct = ((matchResult?.similarity ?: 0f) * 100).roundToInt()
                            "인식됨: ${matchResult?.name} (유사도 $pct%)"
                        }
                        else -> {
                            val pct = ((matchResult?.similarity ?: 0f) * 100).roundToInt()
                            "미등록 사용자 (최고 유사도 $pct%)"
                        }
                    }
                    val resultColor = when {
                        matchResult?.isRecognized == true -> TossGreen
                        latestBox != null && registeredFaces.isNotEmpty() -> TossRed
                        else -> TossDark
                    }

                    Text(
                        text = resultText,
                        style = MaterialTheme.typography.titleMedium,
                        color = resultColor
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("인식 임계값 (Threshold)", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${(threshold * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = TossBlue
                        )
                    }
                    Slider(
                        value = threshold,
                        onValueChange = { threshold = it },
                        valueRange = 0.65f..0.95f,
                        colors = SliderDefaults.colors(
                            thumbColor = TossBlue,
                            activeTrackColor = TossBlue,
                            inactiveTrackColor = TossBlueLight
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showRegisterDialog = true },
                            enabled = latestEmbedding != null,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TossBlue)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("현재 얼굴 등록", maxLines = 1, softWrap = false, fontSize = 14.sp)
                        }
                        if (registeredFaces.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    registeredFaces = faceRepository.clearAll()
                                    matchResult = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                border = BorderStroke(1.dp, TossBorder)
                            ) {
                                Text("전체 삭제", maxLines = 1, softWrap = false, color = TossDark)
                            }
                        }
                    }
                }
            }
        }

        // 3. 등록된 사용자 목록
        item {
            Text(
                text = "등록된 얼굴 목록 (${registeredFaces.size}명)",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (registeredFaces.isEmpty()) {
            item {
                Text(
                    text = "등록된 얼굴이 없습니다. 카메라에 얼굴을 비춘 뒤 등록해 보세요.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        items(registeredFaces) { face ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, TossBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(face.name, fontWeight = FontWeight.SemiBold, color = TossDark)
                        Text("등록 시각: ${face.registeredAt}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = {
                        registeredFaces = faceRepository.deleteFace(face.name)
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "삭제", tint = TossGray500)
                    }
                }
            }
        }
    }

    if (showRegisterDialog) {
        AlertDialog(
            onDismissRequest = { showRegisterDialog = false },
            title = { Text("안면인식 사용자 등록", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = inputName,
                    onValueChange = { inputName = it },
                    label = { Text("이름 (예: 윤명준)") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val emb = latestEmbedding
                        if (emb != null && inputName.isNotBlank()) {
                            registeredFaces = faceRepository.saveFace(inputName, emb)
                            inputName = ""
                            showRegisterDialog = false
                            audioManager.playBeep(isSuccess = true)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TossBlue)
                ) {
                    Text("저장", maxLines = 1, softWrap = false)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRegisterDialog = false }) {
                    Text("취소", maxLines = 1, softWrap = false)
                }
            }
        )
    }
}

private fun rotateBitmapIfNeeded(bitmap: Bitmap, rotationDegrees: Int): Bitmap {
    if (rotationDegrees == 0) return bitmap
    val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}
