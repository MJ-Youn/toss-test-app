package kr.co.ymtech.tosstest.rfid

import android.app.Activity
import android.content.Context
import android.hardware.usb.UsbManager
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.view.KeyEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 내장 NFC 하드웨어 상태를 나타내는 열거형
 */
enum class NfcStatus(val label: String) {
    NOT_SUPPORTED("내장 NFC 미지원 (또는 커스텀 롬 드라이버 없음)"),
    DISABLED("내장 NFC 비활성화됨 (설정에서 켜기 필요)"),
    ENABLED("내장 NFC 활성화됨 (태그 대기 중)")
}

/**
 * 읽어들인 RFID / NFC 카드 정보 데이터 모델
 *
 * @property uidHex 16진수 표기 고유 아이디 (예: "04:A1:2B:3C")
 * @property uidDecimal 10진수 변환 고유 아이디
 * @property source 인식 경로 ("내장 NFC" 또는 "USB RFID(HID)")
 * @property techList 지원 기술 목록 (예: "NfcA, MifareClassic")
 * @property timestamp 인식 시각 (HH:mm:ss)
 */
data class CardReadRecord(
    val uidHex: String,
    val uidDecimal: String,
    val source: String,
    val techList: String,
    val timestamp: String
)

/**
 * USB OTG 포트에 연결된 장치 정보 모델
 */
data class UsbDeviceInfo(
    val deviceName: String,
    val productName: String,
    val vendorId: Int,
    val productId: Int
)

/**
 * 내장 NFC(NfcAdapter) 및 외장 USB RFID 리더기(HID 키보드 입력 + UsbManager)를 통합 관리하는 매니저
 *
 * @author 윤명준 (MJ Yune)
 */
class RfidNfcManager(private val context: Context) {

    private val nfcAdapter: NfcAdapter? = NfcAdapter.getDefaultAdapter(context)
    private val usbManager: UsbManager? = context.getSystemService(Context.USB_SERVICE) as? UsbManager
    private val hidBuffer = StringBuilder()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.KOREA)

    /**
     * 현재 단말기의 내장 NFC 상태를 반환합니다.
     */
    fun getNfcStatus(): NfcStatus {
        return when {
            nfcAdapter == null -> NfcStatus.NOT_SUPPORTED
            !nfcAdapter.isEnabled -> NfcStatus.DISABLED
            else -> NfcStatus.ENABLED
        }
    }

    /**
     * 포그라운드 NFC ReaderMode를 활성화하여 태그 UID를 콜백으로 전달합니다.
     *
     * @param activity 현재 활성화된 Activity
     * @param onCardRead 카드가 읽혔을 때 호출되는 콜백
     */
    fun enableNfcReaderMode(activity: Activity, onCardRead: (CardReadRecord) -> Unit) {
        val adapter = nfcAdapter ?: return
        if (!adapter.isEnabled) return

        val flags = NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V or
            NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS

        adapter.enableReaderMode(
            activity,
            { tag: Tag ->
                val uidBytes = tag.id ?: ByteArray(0)
                val uidHex = uidBytes.joinToString(":") { "%02X".format(it) }
                val uidDecimal = bytesToUnsignedDecimal(uidBytes)
                val techList = tag.techList
                    ?.joinToString(", ") { it.substringAfterLast('.') }
                    .orEmpty()

                val record = CardReadRecord(
                    uidHex = uidHex.ifEmpty { "알 수 없음" },
                    uidDecimal = uidDecimal,
                    source = "내장 NFC",
                    techList = techList.ifEmpty { "-" },
                    timestamp = timeFormat.format(Date())
                )
                activity.runOnUiThread { onCardRead(record) }
            },
            flags,
            null
        )
    }

    /**
     * 포그라운드 NFC ReaderMode를 비활성화합니다.
     */
    fun disableNfcReaderMode(activity: Activity) {
        nfcAdapter?.disableReaderMode(activity)
    }

    /**
     * 외장 USB RFID 리더기(HID 키보드 에뮬레이션 방식)의 키 입력을 버퍼링하여
     * Enter 키가 입력되면 카드 UID 레코드로 변환합니다.
     *
     * @return Enter로 카드 입력이 완료되었으면 CardReadRecord, 아니면 null
     */
    fun handleUsbHidKeyEvent(event: KeyEvent): CardReadRecord? {
        if (event.action != KeyEvent.ACTION_DOWN) return null

        // 엔터 키가 들어오면 누적된 버퍼를 카드 UID로 확정
        if (event.keyCode == KeyEvent.KEYCODE_ENTER || event.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
            val rawUid = hidBuffer.toString().trim()
            hidBuffer.clear()
            if (rawUid.isEmpty()) return null

            return CardReadRecord(
                uidHex = rawUid,
                uidDecimal = rawUid.toLongOrNull()?.toString() ?: "-",
                source = "USB RFID (HID)",
                techList = "USB Keyboard Emulation",
                timestamp = timeFormat.format(Date())
            )
        }

        // 출력 가능한 ASCII 문자만 버퍼에 추가
        val unicodeChar = event.unicodeChar
        if (unicodeChar != 0 && !Character.isISOControl(unicodeChar)) {
            hidBuffer.append(unicodeChar.toChar())
        }
        return null
    }

    /**
     * 현재 USB OTG에 연결된 장치 목록을 조회합니다.
     */
    fun getConnectedUsbDevices(): List<UsbDeviceInfo> {
        val deviceMap = usbManager?.deviceList ?: return emptyList()
        return deviceMap.values.map { device ->
            UsbDeviceInfo(
                deviceName = device.deviceName,
                productName = device.productName ?: "이름 없는 USB 장치",
                vendorId = device.vendorId,
                productId = device.productId
            )
        }
    }

    /**
     * 바이트 배열을 부호 없는 10진수 문자열로 변환합니다.
     */
    private fun bytesToUnsignedDecimal(bytes: ByteArray): String {
        if (bytes.isEmpty()) return "-"
        var result = 0L
        for (b in bytes) {
            result = (result shl 8) or (b.toLong() and 0xFFL)
        }
        return result.toString()
    }
}
