package kr.co.ymtech.tosstest.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.co.ymtech.tosstest.rfid.CardReadRecord
import kr.co.ymtech.tosstest.rfid.NfcStatus
import kr.co.ymtech.tosstest.rfid.RfidNfcManager
import kr.co.ymtech.tosstest.rfid.UsbDeviceInfo
import kr.co.ymtech.tosstest.ui.theme.TossBlue
import kr.co.ymtech.tosstest.ui.theme.TossBlueLight
import kr.co.ymtech.tosstest.ui.theme.TossBorder
import kr.co.ymtech.tosstest.ui.theme.TossDark
import kr.co.ymtech.tosstest.ui.theme.TossGray500
import kr.co.ymtech.tosstest.ui.theme.TossGray700
import kr.co.ymtech.tosstest.ui.theme.TossGreen
import kr.co.ymtech.tosstest.ui.theme.TossOrange
import kr.co.ymtech.tosstest.ui.theme.TossRed

/**
 * RFID 및 내장 NFC 카드 읽기 테스트 화면 (레이아웃 깨짐 방지 및 모던 UI 적용)
 *
 * @author 윤명준 (MJ Yune)
 */
@Composable
fun RfidNfcScreen(
    nfcStatus: NfcStatus,
    cardHistory: List<CardReadRecord>,
    rfidNfcManager: RfidNfcManager,
    onClearHistory: () -> Unit,
    onRefreshStatus: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var usbDevices by remember { mutableStateOf<List<UsbDeviceInfo>>(rfidNfcManager.getConnectedUsbDevices()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 최근 인식된 카드 강조 카드 (가장 중요한 정보를 상단에 배치)
        item {
            val latest = cardHistory.firstOrNull()
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = TossBlueLight),
                border = BorderStroke(1.dp, TossBlue.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "최근 읽은 카드 정보",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TossBlue
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (latest == null) {
                        Text(
                            text = "카드를 단말기 NFC 영역 또는 USB RFID 리더기에 태깅해 주세요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TossDark
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = latest.uidHex,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TossDark
                                )
                                Text(
                                    text = "10진수: ${latest.uidDecimal}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TossGray700
                                )
                                Text(
                                    text = "${latest.source} · ${latest.techList} · ${latest.timestamp}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TossGray700
                                )
                            }
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(latest.uidHex))
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "UID 복사", tint = TossBlue)
                            }
                        }
                    }
                }
            }
        }

        // 2. 내장 NFC 상태 카드
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, TossBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Nfc,
                            contentDescription = null,
                            tint = TossBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "내장 NFC 상태",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = onRefreshStatus) {
                            Icon(Icons.Default.Refresh, contentDescription = "상태 새로고침", tint = TossGray700)
                        }
                    }

                    val statusColor = when (nfcStatus) {
                        NfcStatus.ENABLED -> TossGreen
                        NfcStatus.DISABLED -> TossOrange
                        NfcStatus.NOT_SUPPORTED -> TossRed
                    }
                    Surface(
                        color = statusColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = nfcStatus.label,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            color = statusColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (nfcStatus == NfcStatus.DISABLED) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TossBlue)
                        ) {
                            Text("NFC 설정 화면 열기", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // 3. USB OTG 외장 RFID 리더기 연결 상태 카드 (버튼 세로 깨짐 방지)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, TossBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Usb,
                            contentDescription = null,
                            tint = TossBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "USB 외장 RFID 리더기",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { usbDevices = rfidNfcManager.getConnectedUsbDevices() },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, TossBorder)
                        ) {
                            Text(
                                text = "장치 스캔",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "HID(키보드) 방식 USB 리더기를 꽂고 카드를 태깅하면 자동으로 UID가 기록됩니다.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    if (usbDevices.isEmpty()) {
                        Text(
                            text = "연결된 USB OTG 장치 없음",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TossGray500
                        )
                    } else {
                        usbDevices.forEach { dev ->
                            Text(
                                text = "• ${dev.productName} (VID: ${dev.vendorId}, PID: ${dev.productId})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        // 4. 태그 히스토리 헤더
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "태그 이력 (${cardHistory.size}건)",
                    style = MaterialTheme.typography.titleMedium
                )
                if (cardHistory.isNotEmpty()) {
                    IconButton(onClick = onClearHistory) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "이력 초기화", tint = TossGray500)
                    }
                }
            }
        }

        if (cardHistory.isEmpty()) {
            item {
                Text(
                    text = "아직 인식된 카드 이력이 없습니다.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }

        // 5. 태그 히스토리 목록
        items(cardHistory) { record ->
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
                        Text(record.uidHex, fontWeight = FontWeight.SemiBold, color = TossDark)
                        Text("${record.source} · ${record.techList}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(record.timestamp, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
