package kr.co.ymtech.tosstest

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kr.co.ymtech.tosstest.audio.AudioTestManager
import kr.co.ymtech.tosstest.face.FaceRepository
import kr.co.ymtech.tosstest.rfid.CardReadRecord
import kr.co.ymtech.tosstest.rfid.NfcStatus
import kr.co.ymtech.tosstest.rfid.RfidNfcManager
import kr.co.ymtech.tosstest.ui.AudioTestScreen
import kr.co.ymtech.tosstest.ui.FaceRecognitionScreen
import kr.co.ymtech.tosstest.ui.HomeScreen
import kr.co.ymtech.tosstest.ui.RfidNfcScreen
import kr.co.ymtech.tosstest.ui.TestRoute
import kr.co.ymtech.tosstest.ui.theme.TossBg
import kr.co.ymtech.tosstest.ui.theme.TossDark
import kr.co.ymtech.tosstest.ui.theme.TossTestTheme

/**
 * 토스 단말기(리니지OS 18) 하드웨어 검증용 테스트 앱 메인 액티비티
 * - 메인 홈 화면에서 3가지 테스트(RFID/NFC, 오디오, 얼굴인식) 중 하나를 선택해 진입
 *
 * @author 윤명준 (MJ Yune)
 */
class MainActivity : ComponentActivity() {

    private lateinit var rfidNfcManager: RfidNfcManager
    private lateinit var audioManager: AudioTestManager
    private lateinit var faceRepository: FaceRepository

    private val cardHistory = mutableStateListOf<CardReadRecord>()
    private var nfcStatusState by mutableStateOf(NfcStatus.NOT_SUPPORTED)

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemStatusBar()

        rfidNfcManager = RfidNfcManager(this)
        audioManager = AudioTestManager(this)
        faceRepository = FaceRepository(this)
        nfcStatusState = rfidNfcManager.getNfcStatus()

        setContent {
            TossTestTheme {
                var currentRoute by remember { mutableStateOf(TestRoute.HOME) }

                // 테스트 화면에 있을 때 시스템 뒤로가기 시 메인 홈으로 복귀
                BackHandler(enabled = currentRoute != TestRoute.HOME) {
                    currentRoute = TestRoute.HOME
                }

                Scaffold(
                    containerColor = TossBg,
                    topBar = {
                        if (currentRoute != TestRoute.HOME) {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = currentRoute.title,
                                        fontWeight = FontWeight.Bold,
                                        color = TossDark
                                    )
                                },
                                navigationIcon = {
                                    IconButton(onClick = { currentRoute = TestRoute.HOME }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "메인으로 돌아가기",
                                            tint = TossDark
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.White
                                )
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Crossfade(targetState = currentRoute, label = "route_transition") { route ->
                            when (route) {
                                TestRoute.HOME -> HomeScreen(
                                    nfcStatus = nfcStatusState,
                                    registeredFaceCount = faceRepository.getAllFaces().size,
                                    onNavigate = { target -> currentRoute = target }
                                )
                                TestRoute.RFID_NFC -> RfidNfcScreen(
                                    nfcStatus = nfcStatusState,
                                    cardHistory = cardHistory,
                                    rfidNfcManager = rfidNfcManager,
                                    onClearHistory = { cardHistory.clear() },
                                    onRefreshStatus = { nfcStatusState = rfidNfcManager.getNfcStatus() }
                                )
                                TestRoute.AUDIO -> AudioTestScreen(audioManager = audioManager)
                                TestRoute.FACE -> FaceRecognitionScreen(
                                    faceRepository = faceRepository,
                                    audioManager = audioManager
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        nfcStatusState = rfidNfcManager.getNfcStatus()
        rfidNfcManager.enableNfcReaderMode(this) { record ->
            cardHistory.add(0, record)
            audioManager.playBeep(isSuccess = true)
        }
    }

    override fun onPause() {
        super.onPause()
        rfidNfcManager.disableNfcReaderMode(this)
    }

    /**
     * 외장 USB RFID 리더기(HID 키보드 에뮬레이션)에서 들어오는 키 입력을 가로채서 처리합니다.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val record = rfidNfcManager.handleUsbHidKeyEvent(event)
        if (record != null) {
            cardHistory.add(0, record)
            audioManager.playBeep(isSuccess = true)
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemStatusBar()
    }

    /**
     * 상단 Android 상태바(시계, 배터리, 와이파이 아이콘)를 숨겨 전용 단말기처럼 전체 화면으로 표시합니다.
     */
    private fun hideSystemStatusBar() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.statusBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onDestroy() {
        super.onDestroy()
        audioManager.release()
    }
}
