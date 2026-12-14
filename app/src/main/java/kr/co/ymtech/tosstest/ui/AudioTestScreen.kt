package kr.co.ymtech.tosstest.ui

import android.media.AudioManager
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.co.ymtech.tosstest.audio.AudioTestManager
import kr.co.ymtech.tosstest.ui.theme.TossBlue
import kr.co.ymtech.tosstest.ui.theme.TossBlueLight
import kr.co.ymtech.tosstest.ui.theme.TossBorder
import kr.co.ymtech.tosstest.ui.theme.TossDark
import kr.co.ymtech.tosstest.ui.theme.TossGray500
import kr.co.ymtech.tosstest.ui.theme.TossGray700

/**
 * 오디오 출력(TTS/비프음) 및 음소거 모드 테스트 화면 (텍스트 겹침·버튼 깨짐 수정 및 모던 UI 적용)
 *
 * @author 윤명준 (MJ Yune)
 */
@Composable
fun AudioTestScreen(audioManager: AudioTestManager) {
    val maxVolume = remember { audioManager.getMaxMusicVolume().coerceAtLeast(1) }
    var currentVolume by remember { mutableIntStateOf(audioManager.getCurrentMusicVolume()) }
    var isMuted by remember { mutableStateOf(audioManager.isMusicMuted()) }
    var ringerMode by remember { mutableIntStateOf(audioManager.getRingerMode()) }
    var ttsText by remember { mutableStateOf("윤명준 팀장님, 출근이 정상 처리되었습니다.") }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 미디어 볼륨 및 음소거 모드 제어 (제목과 스위치 겹침 완전 방지)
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
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = TossBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "미디어 볼륨 & 음소거",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = isMuted,
                            onCheckedChange = { checked ->
                                audioManager.setMusicMute(checked)
                                isMuted = checked
                                currentVolume = audioManager.getCurrentMusicVolume()
                                statusMessage = if (checked) "미디어 음소거가 켜졌습니다." else "미디어 음소거가 해제되었습니다."
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = TossBlue
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isMuted) "현재 상태: 음소거 (Mute)" else "현재 볼륨",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TossGray700
                        )
                        Text(
                            text = "$currentVolume / $maxVolume",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = TossBlue
                        )
                    }
                    Slider(
                        value = currentVolume.toFloat(),
                        onValueChange = { value ->
                            val newVol = value.toInt()
                            currentVolume = newVol
                            audioManager.setMusicVolume(newVol)
                            isMuted = audioManager.isMusicMuted()
                        },
                        valueRange = 0f..maxVolume.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = TossBlue,
                            activeTrackColor = TossBlue,
                            inactiveTrackColor = TossBlueLight
                        )
                    )
                }
            }
        }

        // 2. 시스템 벨소리/알림 모드 (일반 / 진동 / 무음)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, TossBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.NotificationsOff,
                            contentDescription = null,
                            tint = TossBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("시스템 벨소리 모드", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val modes = listOf(
                            AudioManager.RINGER_MODE_NORMAL to "일반",
                            AudioManager.RINGER_MODE_VIBRATE to "진동",
                            AudioManager.RINGER_MODE_SILENT to "무음"
                        )
                        modes.forEach { (mode, label) ->
                            val selected = ringerMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val err = audioManager.setRingerMode(mode)
                                    ringerMode = audioManager.getRingerMode()
                                    statusMessage = err ?: "시스템 모드가 '$label'(으)로 변경되었습니다."
                                },
                                label = {
                                    Text(label, maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TossBlueLight,
                                    selectedLabelColor = TossBlue
                                )
                            )
                        }
                    }
                }
            }
        }

        // 3. 비프음(효과음) 출력 테스트 (버튼 균등 2분할로 줄바꿈 방지)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, TossBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("비프음(효과음) 테스트", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "음소거 스위치를 켠 상태와 끈 상태에서 각각 소리가 정상 제어되는지 확인하세요.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                audioManager.playBeep(isSuccess = true)
                                statusMessage = "성공 비프음을 재생했습니다."
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TossBlue)
                        ) {
                            Text("성공 비프음", maxLines = 1, softWrap = false, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = {
                                audioManager.playBeep(isSuccess = false)
                                statusMessage = "오류 비프음을 재생했습니다."
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            border = BorderStroke(1.dp, TossBorder)
                        ) {
                            Text("오류 비프음", maxLines = 1, softWrap = false, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TossDark)
                        }
                    }
                }
            }
        }

        // 4. 한국어 TTS 음성 안내 테스트
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, TossBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = TossBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("한국어 TTS 음성 출력", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = ttsText,
                        onValueChange = { ttsText = it },
                        label = { Text("출력할 음성 문구") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val err = audioManager.speak(ttsText)
                            statusMessage = err ?: "TTS 음성 출력을 요청했습니다."
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TossBlue)
                    ) {
                        Text("음성으로 말하기", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 상태 알림 메시지
        if (statusMessage != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = TossBlueLight)
                ) {
                    Text(
                        text = statusMessage ?: "",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TossDark
                    )
                }
            }
        }
    }
}
