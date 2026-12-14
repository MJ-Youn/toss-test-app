package kr.co.ymtech.tosstest.ui

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.co.ymtech.tosstest.rfid.NfcStatus
import kr.co.ymtech.tosstest.ui.theme.TossBlue
import kr.co.ymtech.tosstest.ui.theme.TossBlueLight
import kr.co.ymtech.tosstest.ui.theme.TossBorder
import kr.co.ymtech.tosstest.ui.theme.TossDark
import kr.co.ymtech.tosstest.ui.theme.TossGray500
import kr.co.ymtech.tosstest.ui.theme.TossGray700
import kr.co.ymtech.tosstest.ui.theme.TossGreen
import kr.co.ymtech.tosstest.ui.theme.TossGreenLight
import kr.co.ymtech.tosstest.ui.theme.TossOrange
import kr.co.ymtech.tosstest.ui.theme.TossPurple
import kr.co.ymtech.tosstest.ui.theme.TossPurpleLight

/**
 * 앱 내 이동 가능한 테스트 화면 목록
 */
enum class TestRoute(val title: String) {
    HOME("토스 단말 하드웨어 테스트"),
    RFID_NFC("RFID / NFC 테스트"),
    AUDIO("오디오 테스트"),
    FACE("얼굴인식 테스트")
}

/**
 * 3개의 하드웨어 테스트 메뉴 버튼을 제공하는 모던 대시보드 메인 화면
 *
 * @author 윤명준 (MJ Yune)
 */
@Composable
fun HomeScreen(
    nfcStatus: NfcStatus,
    registeredFaceCount: Int,
    onNavigate: (TestRoute) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 상단 헤더 & 단말기 정보 배지
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = TossBlueLight,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MODEL}",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    color = TossBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "하드웨어 테스트",
                style = MaterialTheme.typography.headlineSmall,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = TossDark
            )
            Text(
                text = "테스트할 항목을 선택해 단말기 동작을 검증하세요.",
                style = MaterialTheme.typography.bodyMedium,
                color = TossGray700
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 1. RFID / NFC 테스트 버튼 카드
        val nfcBadgeText = when (nfcStatus) {
            NfcStatus.ENABLED -> "NFC 활성"
            NfcStatus.DISABLED -> "NFC 꺼짐"
            NfcStatus.NOT_SUPPORTED -> "USB RFID 지원"
        }
        val nfcBadgeColor = when (nfcStatus) {
            NfcStatus.ENABLED -> TossGreen
            NfcStatus.DISABLED -> TossOrange
            NfcStatus.NOT_SUPPORTED -> TossGray700
        }

        HomeMenuCard(
            title = "RFID / NFC 테스트",
            description = "내장 NFC 및 USB 외장 리더기 카드 UID 인식",
            badgeText = nfcBadgeText,
            badgeColor = nfcBadgeColor,
            icon = Icons.Default.Nfc,
            iconTint = TossBlue,
            iconBg = TossBlueLight,
            onClick = { onNavigate(TestRoute.RFID_NFC) }
        )

        // 2. 오디오 테스트 버튼 카드
        HomeMenuCard(
            title = "오디오 테스트",
            description = "스피커 볼륨, 음소거 모드, 비프음 및 TTS 출력",
            badgeText = "스피커 · TTS",
            badgeColor = TossGreen,
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            iconTint = TossGreen,
            iconBg = TossGreenLight,
            onClick = { onNavigate(TestRoute.AUDIO) }
        )

        // 3. 얼굴인식 테스트 버튼 카드
        HomeMenuCard(
            title = "얼굴인식 테스트",
            description = "전면 카메라 동작, 얼굴 등록 및 사용자 구별",
            badgeText = "등록 ${registeredFaceCount}명",
            badgeColor = TossPurple,
            icon = Icons.Default.Face,
            iconTint = TossPurple,
            iconBg = TossPurpleLight,
            onClick = { onNavigate(TestRoute.FACE) }
        )
    }
}

@Composable
private fun HomeMenuCard(
    title: String,
    description: String,
    badgeText: String,
    badgeColor: Color,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, TossBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 좌측 아이콘 배지
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // 중앙 텍스트 영역
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 13.sp,
                    color = TossGray700,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    color = badgeColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = badgeText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        color = badgeColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = TossGray500,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
