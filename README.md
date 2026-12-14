# 토스 단말기 (LineageOS 18) 하드웨어 테스트 앱

리니지OS 18(Android 11 / API 30)이 설치된 토스 프론트 단말기의 핵심 하드웨어 기능을 사전에 검증하기 위한 **Kotlin + Jetpack Compose** 테스트 앱입니다.

---

## 🧪 포함 기능

1. **RFID / NFC 테스트 (`RFID/NFC` 탭)**
    - **내장 NFC (`NfcAdapter`)**: 단말기 내장 NFC 드라이버 활성화 여부 확인 및 태그 UID(Hex / 10진수), 지원 기술(TechList) 읽기
    - **외장 USB RFID 리더기 (HID 키보드 방식)**: USB OTG로 연결된 리더기에서 들어오는 카드 번호 자동 캡처
    - **USB 장치 스캔**: `UsbManager`를 통한 연결 USB 장치(VID/PID) 조회
2. **오디오 & 음소거 테스트 (`오디오` 탭)**
    - 미디어 스트림(`STREAM_MUSIC`) 볼륨 조절 및 음소거 스위치
    - 시스템 벨소리 모드(일반 / 진동 / 무음) 전환 테스트
    - 비프음(`ToneGenerator`) 및 한국어 TTS(`TextToSpeech`) 음성 출력 테스트
3. **전면 카메라 & 안면인식 테스트 (`안면인식` 탭)**
    - `CameraX` 기반 전면 카메라 실시간 프리뷰 및 얼굴 바운딩 박스 오버레이
    - `Google ML Kit Face Detection` + 경량 특징 벡터 기반 얼굴 등록(로컬 저장) 및 사람 구별 테스트
    - 인식 임계값(Threshold) 실시간 튜닝 슬라이더

---

## 📋 테스트 가능 환경 및 Dependency 정보 (Linux 기준)

### 1. 권장 호스트 환경

- **OS**: Ubuntu 22.04 / 24.04 LTS 등 일반 Linux (`x86_64`, 에뮬레이터 실행 시 CPU 가상화 VT-x / AMD-V 지원 필요)
- **타겟 단말기**: 토스 프론트 (LineageOS 18 / Android 11, `minSdk = 26`, `targetSdk = 34`)

### 2. 시스템 및 빌드 Dependency

| 구분                | 버전 / 패키지                                | 비고                                       |
| ------------------- | -------------------------------------------- | ------------------------------------------ |
| **JDK**             | OpenJDK 21 (`openjdk-21-jdk`)                | `compileOptions` / `jvmTarget = "21"`      |
| **Gradle**          | 8.9                                          | `gradle/wrapper/gradle-wrapper.properties` |
| **AGP / Kotlin**    | AGP 8.7.2 / Kotlin 2.0.21                    | `gradle/libs.versions.toml`                |
| **Android SDK**     | `platforms;android-34`, `build-tools;34.0.0` | `platform-tools`(ADB) 포함                 |
| **에뮬레이터 가속** | `qemu-kvm`, `libvirt-daemon-system`          | Linux 로컬 에뮬레이터 실행용               |

### 3. 주요 앱 라이브러리 Dependency

| 라이브러리                                       | 버전         | 용도                              |
| ------------------------------------------------ | ------------ | --------------------------------- |
| Jetpack Compose BOM                              | `2024.11.00` | Material 3 기반 UI                |
| CameraX (`core`, `camera2`, `lifecycle`, `view`) | `1.4.0`      | 전면 카메라 프리뷰 및 프레임 분석 |
| Google ML Kit (`face-detection`)                 | `16.1.7`     | 온디바이스 얼굴 및 랜드마크 검출  |

---

## 🛠️ Linux 개발·테스트 환경 설정

### 1. JDK 21 및 필수 패키지 설치 (Ubuntu/Debian 기준)

```bash
sudo apt update
sudo apt install -y openjdk-21-jdk unzip wget gradle qemu-kvm libvirt-daemon-system
```

KVM 그룹 권한을 추가합니다(에뮬레이터 실행 시 필요, 적용 후 재로그인):

```bash
sudo usermod -aG kvm $USER
```

### 2. Android SDK (Command-line Tools) 설치

```bash
mkdir -p $HOME/Android/Sdk/cmdline-tools
cd $HOME/Android/Sdk/cmdline-tools

# Android Command-line Tools 다운로드 및 압축 해제 (최신 URL은 developer.android.com/studio 확인)
wget -q https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -O cmdtools.zip
unzip -q cmdtools.zip && mv cmdline-tools latest && rm cmdtools.zip
```

`~/.bashrc`에 환경변수를 추가하고 반영합니다:

```bash
cat << 'EOF' >> ~/.bashrc
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=$HOME/Android/Sdk
export PATH="$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator"
EOF

source ~/.bashrc
```

필수 Android SDK 및 에뮬레이터 이미지를 설치합니다:

```bash
yes | sdkmanager --licenses
sdkmanager "platforms;android-34" "build-tools;34.0.0" "platform-tools" "emulator" "system-images;android-30;google_apis;x86_64"
```

### 3. (선택) IDE 추천 확장 프로그램 (`.kt` 지원)

VS Code / Antigravity IDE 사용 시 아래 확장을 설치하면 Kotlin 문법 강조·자동완성·Gradle 빌드가 편리합니다.

- **`Kotlin` (`fwcd.kotlin`)**: `.kt` 문법 하이라이팅 및 Kotlin Language Server 지원 _(대안: `mathiasfrohlich.Kotlin`)_
- **`Gradle for Java` (`vscjava.vscode-gradle`)**: Gradle 태스크 조회 및 실행
- **`Extension Pack for Java` (`vscjava.vscode-java-pack`)**: JVM/Gradle 프로젝트 인식 보조

---

## 🖥️ 1. 로컬 에뮬레이터로 테스트하기 (Local)

실제 토스 단말기 없이도 Linux 화면에 **Android 11(API 30) 에뮬레이터**를 띄워 UI, 탭 전환, 오디오(TTS/비프음) 등을 먼저 검증할 수 있습니다.

### 1) 가상 단말기(AVD) 생성 및 실행

```bash
# 최초 1회 가상 단말기 생성
avdmanager create avd -n toss_sim -k "system-images;android-30;google_apis;x86_64"

# 에뮬레이터 창 실행 (백그라운드)
emulator -avd toss_sim &
```

### 2) APK 빌드 및 에뮬레이터에 설치

```bash
# 프로젝트 루트에서 Debug APK 빌드
gradle assembleDebug

# 부팅 완료된 에뮬레이터에 설치
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

_(참고: 내장 NFC 물리 태깅과 USB OTG 외장 RFID 리더기는 에뮬레이터에서 테스트할 수 없으므로 아래 실단말 절차로 검증합니다.)_

---

## 📱 2. 실제 토스 단말기(LineageOS 18)에 앱 설치 및 실행 방법

### 1) 단말기 USB 디버깅 설정

1. `[설정] > [태블릿 정보] > [빌드 번호]`를 **7번 연속 터치**하여 개발자 옵션 활성화
2. `[설정] > [시스템] > [개발자 옵션] > [USB 디버깅]` 활성화

### 2) Linux 호스트 연결 및 기기 확인

1. Linux PC와 토스 단말기를 USB 케이블로 연결
2. 단말기 화면에 뜨는 **"USB 디버깅 허용"** 팝업 승인
3. 터미널에서 기기 인식 확인:
    ```bash
    adb devices
    ```
    _(권한 오류 `no permissions`가 뜨면 `sudo adb kill-server && sudo adb start-server` 또는 `udev` 규칙을 추가하세요.)_

### 3) 앱 설치 및 실행

```bash
# Debug APK가 없다면 먼저 빌드
gradle assembleDebug

# 실단말기에 설치 (에뮬레이터가 같이 떠 있다면 -s <시리얼번호> 지정)
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 4) 실시간 로그 확인

앱 동작 중 NFC/카메라/RFID/오류 로그를 확인하려면:

```bash
adb logcat -s AndroidRuntime:E System.err:W
```

### 💡 팁: USB 포트에 외장 RFID 리더기를 꽂은 채로 배포/디버깅하기

단말기의 USB-C 포트가 1개뿐이라 외장 RFID 리더기를 꽂아야 할 때는, 최초 USB 연결 상태에서 무선 ADB를 열어두면 케이블을 뽑고도 Wi-Fi로 배포할 수 있습니다.

```bash
adb tcpip 5555
adb connect <토스단말기_WiFi_IP>:5555
```

---

## 🔄 3. 에뮬레이터·앱 중지 / 재구동 및 재배포 방법

### 1) 에뮬레이터 중지 및 재구동

```bash
# 에뮬레이터 정상 종료
adb emu kill

# (응답이 없을 경우 강제 종료)
pkill -f qemu-system

# 에뮬레이터 다시 띄우기
emulator -avd toss_sim &
adb wait-for-device
```

### 2) 앱 중지 및 재실행 (에뮬레이터 · 실단말 공통)

```bash
# 앱 프로세스 강제 종료
adb shell am force-stop kr.co.ymtech.tosstest

# 앱 다시 실행 (메인 화면 바로 띄우기)
adb shell am start -n kr.co.ymtech.tosstest/.MainActivity
```

### 3) 코드 수정 후 원라인 재빌드 & 재배포

```bash
gradle assembleDebug && adb install -r app/build/outputs/apk/debug/app-debug.apk && adb shell am start -n kr.co.ymtech.tosstest/.MainActivity
```

### 4) 앱 데이터(등록 얼굴 등)까지 완전히 지우고 재설치할 때

```bash
adb uninstall kr.co.ymtech.tosstest
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## 🔄 3. 에뮬레이터·앱 중지 / 재구동 및 재배포 방법

### 1) 에뮬레이터 중지 및 재구동

```bash
# 에뮬레이터 정상 종료
adb emu kill

# (응답이 없을 경우 강제 종료)
pkill -f qemu-system

# 에뮬레이터 다시 띄우기
emulator -avd toss_sim &
adb wait-for-device
```

### 2) 앱 중지 및 재실행 (에뮬레이터 · 실단말 공통)

```bash
# 앱 프로세스 강제 종료
adb shell am force-stop kr.co.ymtech.tosstest

# 앱 다시 실행 (메인 화면 바로 띄우기)
adb shell am start -n kr.co.ymtech.tosstest/.MainActivity
```

### 3) 코드 수정 후 원라인 재빌드 & 재배포

```bash
gradle assembleDebug && adb install -r app/build/outputs/apk/debug/app-debug.apk && adb shell am start -n kr.co.ymtech.tosstest/.MainActivity
```

### 4) 앱 데이터(등록 얼굴 등)까지 완전히 지우고 재설치할 때

```bash
adb uninstall kr.co.ymtech.tosstest
adb install app/build/outputs/apk/debug/app-debug.apk
```
