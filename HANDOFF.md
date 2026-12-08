# 씀 가계부 (SSM) 작업 인수인계 문서 (HANDOFF)

- **최종 갱신 시각**: 2026-12-08 16:07 KST
- **작업 주체**: Codex → Google Antigravity 연속 작업 중 (향후 Codex 복귀 시 즉시 재개 가능)
- **프로젝트 경로**: `/Users/imac/Documents/ChatGPT/씀 가계부`
- **대상 앱**: `com.ssm.app` (현재 기기 설치 버전 `2.0.1 / versionCode 21`, 작업 트리 버전 `2.1.0 / versionCode 22`)

---

## 1. 현재 개발 진행 상태

- **2.1 리뉴얼 기능 + 핀터레스트 기반 디자인 전면 개편 + 웰컴 애니메이션 + 1×1·2×1 홈 화면 위젯 + 앱 전체 iOS 스타일 물리 기반 모션 시스템 구현 및 실기기 검증 완료**.
- **이번 세션 구현 내역**:
  1. **iOS 스타일 물리 기반 모션 시스템 (`SpringPhysics.java`, `SpringAnimator.java`, `SsmHaptics.java`, `PhysicsScrollView.java`, `SwipePagerLayout.java`)**:
     - **실제 감쇠 조화 진동자 물리 엔진**: Hooke 법칙($F = -k(x - x_{\text{target}}) - c v$)을 `2ms` 서브스텝으로 적분하여 60Hz/90Hz/120Hz 주사율에 관계없이 동일한 물리 궤적을 유지.
     - **Choreographer VSYNC 120Hz 프레임 동기화**: `SpringAnimator`가 디스플레이 주사율에 직결되며, 진행 중 즉시 인터럽트(`interrupt()`), 잔여 속도 승계, 픽셀 공간/정규화 스케일 공간 별도 수렴 임계치(과도한 바운스 없는 `dampingRatio = 0.84~0.90`) 지원.
     - **Apple UIScrollView Rubber Band 탄성 경계**: $f(d, D) = (1 - \frac{1}{|d|\cdot 0.55 / D + 1}) \cdot D \cdot \operatorname{sign}(d)$ 공식을 세로 상·하단 오버스크롤(`PhysicsScrollView`), 메인 4탭 양 끝 경계(`SwipePagerLayout`), 웰컴 하단 당김, 월 선택기 드래그에 일관 적용.
     - **실시간 1:1 손가락 동기화 & 속도 투영 스냅**: 4개 메인 탭(`홈 ↔ 거래 ↔ 분석 ↔ 설정`) 전체 가로 스와이프 시 1:1 이동 + 미세 깊이 스케일·투명도 + 하단 플로팅 독 활성 필 실시간 연동 + 속도 투영(`DECELERATION_RATE = 0.998`) 커밋/방향 반전 취소.
     - **정교한 햅틱 피드백 & 지연 없는 터치 스케일**: 전환 임계치 교차(`SEGMENT_TICK`/`CLOCK_TICK`), 페이지 커밋(`CONFIRM`), 경계 도달(`SEGMENT_FREQUENT_TICK`/`TEXT_HANDLE_MOVE`), 벤토 타일·독 탭·분석 막대 `attachSpringPress`(클릭 지연 0ms).
     - **모션 감소 접근성 준수**: `ValueAnimator.areAnimatorsEnabled()`가 꺼진 경우 스프링/러버밴드 왜곡 없이 즉시 정착하며 제스처 전환 기능은 정상 유지.
  2. **핀터레스트 참고 디자인 전면 개편 & 웰컴 애니메이션**:
     - 자체 코인 지갑 캐릭터 **“씀이”(`SsmGraphics.SsmBuddy`)** 및 벤토 코너 미니 그래픽 4종(`COIN_PLUS`, `RECEIPT_CHECK`, `PIGGY_JAR`, `SPARK_CROWN`).
     - 소비 리더보드 원형 그래프를 **5단계 모노톤 옵시디언–바이올렛–소프트 아이리스–미스트 라벤더–스톤**으로 절제.
     - 플로팅 옵시디언 캡슐 + 차트뢰즈 라임(`#C9E84B`) 활성 필 하단 독, 2열 벤토 액션 타일, 크림-라임 예산 카드.
     - 웰컴 화면 궤도 링·부유 모션·3초 진행 바·위로 스와이프 즉시 진입 지원.
  3. **Android 홈 화면 위젯 (1×1 & 2×1)**:
     - `SsmWidgetSmallProvider`(1×1 축약 순소비), `SsmWidgetWideProvider`(2×1 순소비·남은 예산/건수 + 우측 라임 `+` 빠른 추가 딥링크), `금액 숨김`/`앱 잠금` 시 `••••` 마스킹 보호, 거래·복원·예산·날짜 변경 시 자동 갱신.

### 로컬 개발·빌드·검증 환경 경로
- **JDK 17**: `/tmp/sseum-devtools/jdk-17.0.21.1+2/Contents/Home`
- **Android SDK (API 36)**: `/tmp/sseum-devtools/sdk`
- **Gradle Cache**: `/tmp/sseum-devtools/gradle-cache`
- **ADB**: `/tmp/sseum-adb.cdyjrt/platform-tools/adb`
- **연결 기기**: `R3CXC0M34RR` (`SM_S936N`, Galaxy S25+)
- **개인 업데이트용 서명 키스토어**:
  - 원본(`ANDROID_USER_HOME`): `/tmp/sseum-devtools/android-user/debug.keystore`
  - 영구 백업본: `/Users/imac/.android/ssm-signing/ssm-personal-update.keystore`
  - **필수**: `com.ssm.app` 업데이트용 APK 빌드 시 반드시 `ANDROID_USER_HOME=/tmp/sseum-devtools/android-user` 지정 (SHA-256: `99a8ba4ba7039a4485bf29ed514179e5c9ce46385733b0a3fc2e1fe9943ba766`).
- **격리 검수 앱 프로젝트**: `/tmp/sseum-devtools/renewal-qa` (`applicationId = com.ssm.app.renewalqa`)
  - **주의**: 계측 테스트는 DB를 초기화하므로 **절대 `com.ssm.app`에 실행하지 말고 `com.ssm.app.renewalqa`에서만 실행**.
- **실기기 기존 거래 사전 지문(Codex 기록)**: `/tmp/sseum-devtools/current-ledger-fingerprint`
  - `count=181 max_id=181 hash=5d6e9e9693c93ea626c8c6142aef78701265f52f7afef078ca6eeeb1c1d54ad8`

---

## 2. 현재 Git 브랜치 및 커밋 SHA

- **브랜치**: `renewal/commercial-20261208`
- **현재 HEAD 커밋 SHA**: `72960a1e000067393b96802c2b178efc30fc099c` (`Merge QA: SSM 2.0 transaction editing regression fixes`)
- **작업 트리 상태**: 기존 Codex 2.1 작업 + Antigravity 디자인 개편·위젯·물리 모션 작업이 미커밋 상태로 보존되어 있음. 기존 미커밋 작업 삭제·덮어쓰기 없음.

---

## 3. 완료 및 미완료 작업

### 완료된 작업
- [x] 기존 작업 인수인계 분석 및 `renewal-review.md` 후속 4건 반영 확인
- [x] 도넛 차트 중앙 라벨 정렬 오류 수정 및 시각 재검증
- [x] 핀터레스트 참고 디자인 전면 개편 & 웰컴 화면 애니메이션 구현
- [x] 1×1, 2×1 Android 홈 화면 위젯 구현 및 실기기 프로바이더 등록·빠른 추가 딥링크 검증
- [x] 앱 전체 iOS 스타일 물리 기반 모션 시스템 구현 (120Hz Choreographer 스프링, Rubber Band, 속도 투영, 중간 인터럽트, 정교한 햅틱, 모션 감소 준수)
- [x] 단위 테스트(37/37)·독립 QA(11/11)·Lint(0 오류)·릴리스 빌드·실기기 계측 회귀 테스트(30/30)·실기기 라이브 제스처 10종 검증 완료
- [x] `HANDOFF.md` 지속 갱신

### 미완료 / 보류 작업
- [ ] **사용자 폰 `com.ssm.app` (2.0.1 → 2.1.0) 실제 인플레이스 업데이트 및 실거래 181건 전후 SHA-256 대조** *(실제 개인 DB 보호를 위해 사용자 승인 후 진행)*
- [ ] **홈 화면 런처에 1×1·2×1 위젯 실제 배치 후 시각·갱신 확인** *(실제 앱 업데이트 후 확인)*
- [ ] **임시 격리 검수 앱(`renewalqa`, `ledgerqa`, `backupqa`) 정리 및 `renewal/commercial-20261208` 브랜치 커밋**
- [ ] **실제 외부 환경·장기 사용 검증(NOT RUN / 미검증)**:
  - 실제 카드사·은행·간편결제 실결제/부분취소 알림 수신 검증
  - 실제 Google/Samsung Calendar & Notion 계정 왕복 동기화 검증
  - 재부팅·절전·알림 권한 철회/재승인 장기 지속성, 타 기기 SAF 복원, Android 9 PIN 인증, 공개 배포 서명 전환

---

## 4. 변경 파일 목록

### Antigravity에서 신규 생성·수정한 주요 파일
- **물리 모션 시스템 (신규)**:
  - `app/src/main/java/com/ssm/app/SpringPhysics.java`
  - `app/src/main/java/com/ssm/app/SpringAnimator.java`
  - `app/src/main/java/com/ssm/app/SsmHaptics.java`
  - `app/src/main/java/com/ssm/app/PhysicsScrollView.java`
  - `app/src/main/java/com/ssm/app/SwipePagerLayout.java`
  - `app/src/test/java/com/ssm/app/SpringPhysicsTest.java`
- **디자인·그래픽·위젯 (신규)**:
  - `HANDOFF.md`
  - `app/src/main/java/com/ssm/app/SsmGraphics.java`
  - `app/src/main/java/com/ssm/app/SsmWidgetHelper.java`
  - `app/src/main/java/com/ssm/app/SsmWidgetSmallProvider.java`
  - `app/src/main/java/com/ssm/app/SsmWidgetWideProvider.java`
  - `app/src/main/res/drawable/bg_widget_*.xml`, `app/src/main/res/layout/widget_ssm_*.xml`, `app/src/main/res/xml/ssm_widget_*.xml`, `app/src/main/res/xml-v31/ssm_widget_*.xml`
- **수정**:
  - `app/src/main/java/com/ssm/app/LedgerUi.java`, `LedgerCharts.java`, `SsmWelcome.java`, `MainActivity.java`, `TransactionRepository.java`, `LedgerBackup.java`
  - `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`, `app/src/test/java/com/ssm/app/CoreLogicTest.java`

### 기존 Codex 작업 파일 (원본 보존)
- `README.md`, `app/build.gradle`, `qa/CoreLogicQa.java`, `.gitignore`, `gradlew`, `gradlew.bat`, `gradle/`, `docs/`, `AppUnlock.java`, `IntegrationSettings.java`, `LedgerPreferences.java`, `LedgerSnapshot.java`, `LedgerTools.java`, `PrivateDialogs.java`, `CalendarSync.java`, `CategoryClassifier.java`, `NotificationParser.java`, `NotionSync.java`, `PaymentNotificationListener.java`, `SecretStore.java`, `SyncCoordinator.java`, `SyncJobService.java`, `Transaction.java`, `TransactionDb.java`, `TransactionId.java`, 아이콘/리소스 및 테스트 파일 일체.

---

## 5. 발견된 오류 및 해결 기록

| # | 발견 시점 | 증상 / 원인 | 조치 | 검증 상태 |
|---|---|---|---|---|
| 1 | 1차 시각 QA | 도넛 중앙 `지출 분류 / 6개` 좌측 치우침·링 겹침 | `MainActivity.java` 도넛 중앙·잠금 제목에 `Gravity.CENTER` 적용 | **해결 PASS** |
| 2 | 격리 앱 설치 | `ANDROID_USER_HOME` 미지정 시 다른 debug 키 서명 불일치 | `ANDROID_USER_HOME=/tmp/sseum-devtools/android-user` 적용 및 `apksigner` SHA-256 일치 확인 | **해결 PASS** |
| 3 | 위젯 Lint 검사 | `UseCompoundDrawables` 2건, `SmallSp (10sp)` 2건 | 최소 글꼴 `11sp` 상향 + `tools:ignore="UseCompoundDrawables"` 적용 | **해결 PASS** |
| 4 | 2차 시각 QA | 홈 히어로 우측 상단 `7건 기록` 라임 배지 줄바꿈 잘림 | `countText.setSingleLine(true)` 및 `WRAP_CONTENT` 적용 | **해결 PASS** |
| 5 | 물리 엔진 단위 테스트 | 정규화 스케일(0..1) 스프링에 픽셀 임계치(`0.25f`) 적용 시 조기 스냅 우려 & 빠른 짧은 플릭 투영 계수(`0.28`) 부족 | `Profile`별 `positionEpsilon`/`velocityEpsilon` 분리(`TACTILE_PRESS`/`BAR_SCALE`), 투영 계수 `0.40`·임계 `0.36 * pageWidth`로 보정 | **해결 PASS (`SpringPhysicsTest` 5/5)** |

---

## 6. 테스트 결과 (최종 수정본 기준, 실제 실행 결과만 기록)

| 구분 | 항목 | 결과 | 상세 |
|---|---|---|---|
| **PASS** | Gradle 단위 테스트 (`testDebugUnitTest`) | **37/37 PASS** | `CoreLogicTest` 9, `IntegrationSyncTest` 5, `NotificationParserTest` 18, `SpringPhysicsTest` 5 (skipped 0, failures 0, errors 0) |
| **PASS** | 독립 핵심 로직 QA (`qa/CoreLogicQa.java`) | **11/11 PASS** | 핵심 파서·ID·분류·재시도 검증 |
| **PASS** | Android Lint (`lintDebug`) | **PASS** | `warningsAsErrors = true`, `abortOnError = true` 기준 0 warnings / 0 errors |
| **PASS** | APK / AAB 빌드 (`assembleDebug`, `assembleRelease`, `bundleRelease`) | **PASS** | `app-debug.apk` (3.1M, 개인 업데이트 서명 SHA-256 일치), `app-release-unsigned.apk` (235K), `app-release.aab` (209K) |
| **PASS** | 실기기 계측 회귀 테스트 (`com.ssm.app.renewalqa` on SM_S936N) | **30/30 PASS** | 백업 9, 마이그레이션 2, UI 7, 거래/동기화 흐름 12 (57.62s) |
| **PASS** | 실기기 라이브 물리 제스처 검증 (`com.ssm.app.renewalqa` on SM_S936N) | **10/10 PASS** | 웰컴 위로 스와이프 진입, 4개 탭 좌/우 연속 스와이프 전환, 양 끝(홈·설정) 경계 러버밴드, 세로 상단 오버스크롤 복원 |
| **PASS** | 실기기 위젯 프로바이더 등록 & 빠른 추가 딥링크 | **PASS** | `SsmWidgetSmallProvider`(1×1)·`SsmWidgetWideProvider`(2×1) 등록 및 `WIDGET_QUICK_ADD` 확인 |
| **PASS** | 실기기 6개 화면 시각 검수 (`com.ssm.app.renewalqa`) | **6/6 PASS** | 웰컴·홈 상단·홈 리더보드·거래·분석·설정 육안 검수 완료 |
| **NOT RUN** | 실기기 `com.ssm.app` 2.0.1 → 2.1.0 업데이트 & 실거래 181건 대조 | **미실행 (승인 대기)** | 사용자 승인 후 전/후 181건 SHA-256 지문 대조 동반 진행 |
| **NOT RUN** | 홈 런처 1×1·2×1 위젯 실제 배치 확인 & 모션 감소 설정 토글 체감 확인 | **미실행** | 실제 `com.ssm.app` 업데이트 후 실기기에서 확인 |
| **NOT RUN** | 실결제/취소 알림, 절전/재부팅, 실제 Calendar·Notion 왕복, 타 기기 복원, Android 9 PIN | **미검증** | 실제 금융 알림·외부 계정·추가 기기 필요 |

---

## 7. 다음 작업 순서

1. **사용자 승인 후 폰의 실제 `com.ssm.app` (2.0.1 → 2.1.0) 안전 업데이트**:
   - 업데이트 직전 `com.ssm.app`의 `ssm.db` 읽기 전용 SHA-256 지문 측정 및 안전 백업
   - `app/build/outputs/apk/debug/app-debug.apk` (`SHA-256: 99a8ba...`)로 `adb install -r --user 0` 인플레이스 업데이트
   - 앱 실행으로 DB v3 → v4 마이그레이션 완료 후 181건 원본 필드 SHA-256 일치 대조
   - 홈 화면 1×1·2×1 위젯 배치 및 120Hz 스와이프/오버스크롤/햅틱 실체감 확인
2. **임시 격리 검수 앱 정리 및 `renewal/commercial-20261208` 브랜치 커밋 + `HANDOFF.md` 최종 SHA 갱신**
