package kr.co.ymtech.tosstest.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * 단말기 오디오 출력(TTS, 비프음) 및 음소거/볼륨 제어를 담당하는 매니저
 *
 * @author 윤명준 (MJ Yune)
 */
class AudioTestManager(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale.KOREAN)
                isTtsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
    }

    fun getCurrentMusicVolume(): Int = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

    fun getMaxMusicVolume(): Int = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    fun setMusicVolume(volume: Int) {
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
    }

    /**
     * 미디어 스트림(STREAM_MUSIC) 음소거 여부를 반환합니다.
     */
    fun isMusicMuted(): Boolean {
        return audioManager.isStreamMute(AudioManager.STREAM_MUSIC) || getCurrentMusicVolume() == 0
    }

    /**
     * 미디어 스트림 음소거 ON/OFF를 전환합니다.
     */
    fun setMusicMute(mute: Boolean) {
        val direction = if (mute) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
    }

    /**
     * 현재 시스템 벨소리/알림 모드(일반, 진동, 무음)를 반환합니다.
     */
    fun getRingerMode(): Int = audioManager.ringerMode

    /**
     * 시스템 벨소리/알림 모드를 변경합니다.
     * Android 7+에서 무음(SILENT) 전환 시 방해금지(DND) 권한이 없으면 SecurityException이 발생할 수 있습니다.
     *
     * @return 성공 여부 (실패 시 안내 메시지 반환)
     */
    fun setRingerMode(mode: Int): String? {
        return try {
            audioManager.ringerMode = mode
            null
        } catch (e: SecurityException) {
            "무음 모드 변경에는 [설정 > 알림 > 방해 금지 권한] 허용이 필요합니다. 대신 미디어 음소거 스위치를 사용해 주세요."
        }
    }

    /**
     * 한국어 TTS 음성을 출력합니다.
     *
     * @return TTS 준비 상태 오류 메시지 (정상 시 null)
     */
    fun speak(text: String): String? {
        if (!isTtsReady) {
            return "TTS 엔진이 아직 초기화되지 않았거나 한국어 음성 데이터가 없습니다."
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "toss_test_tts")
        return null
    }

    /**
     * 카드 태깅 성공/실패 테스트용 내장 비프음(ToneGenerator)을 재생합니다.
     * 음소거 테스트 시 미디어 스트림 볼륨을 따르도록 STREAM_MUSIC을 사용합니다.
     */
    fun playBeep(isSuccess: Boolean) {
        val toneType = if (isSuccess) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK
        val generator = ToneGenerator(AudioManager.STREAM_MUSIC, 90)
        generator.startTone(toneType, 220)
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
