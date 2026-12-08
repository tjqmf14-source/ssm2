# 씀 가계부 (SSM) 작업 인수인계 문서 (HANDOFF)

- **최종 갱신 시각**: 2026-12-08 16:45 KST
- **작업 주체**: Codex → Google Antigravity 연속 개발 완료 (집에서 Codex 또는 Antigravity로 즉시 이어서 개발 가능)
- **프로젝트 경로**: `/Users/imac/Documents/ChatGPT/씀 가계부`
- **백업 원격 저장소 (`ssm2`)**: `https://github.com/tjqmf14-source/ssm2.git` *(로컬 remote 등록 완료 — 터미널 인증 후 1줄 push 필요)*
- **원본 원격 저장소 (`origin`)**: `https://github.com/tjqmf14-source/ssm.git`

---

## 1. Git 브랜치 및 커밋 기준선

- **현재 작업 브랜치**: `renewal/ssm-3.0-cheese-cat` (씀 3.0 — 치즈냥이의 소비 산행)
- **2.1 보존 브랜치**: `renewal/commercial-20261208` (`5e8534c` — 2.1 리뉴얼 + 위젯 + 물리 모션 검증본 보존)
- **main 기준 커밋**: `72960a1e000067393b96802c2b178efc30fc099c`
- **Git Worktree**: 미사용 (단일 작업 트리)
- **집에서 이어하기 위한 GitHub `ssm2` 백업 push 명령**:
  ```sh
  cd "/Users/imac/Documents/ChatGPT/씀 가계부"
  git push -u ssm2 main renewal/commercial-20261208 renewal/ssm-3.0-cheese-cat
  ```
  *(로컬 Mac Keychain에 GitHub HTTPS 자격증명이 아직 저장되지 않아 `git push` 시 인증 프롬프트가 발생하므로, Mac 터미널에서 위 명령 실행 후 GitHub 아이디 + Personal Access Token을 입력하면 안전하게 백업됩니다.)*

---

## 2. 현재 개발 단계 및 완료 기능 (씀 3.0)

- **완료된 단계**: Phase 0 (기준선 보존) → Phase 1 (8비트 픽셀 아트·팔레트) → Phase 2 (실제 DB 지출 산맥·씀냥이 스프라이트·홈 통합) → Phase 3 (10레이어 2.5D 패럴랙스·자이로·시간대·iOS 스프링 물리 모션·햅틱) → Phase 4 (SQLite v5 게임 원장·멱등 `RewardLedger`·레벨업·10개 월드·꾸미기 상점·캠핑 쉼터·보상 상자) → Phase 5 1차 (5탭 `홈·거래·분석·모험·설정` 통합 및 게임/모션 설정).
- **기존 금융 기능 23종 100% 보존**: 알림 자동 감지, 파싱, `transaction_id` 중복 방지, 수동 추가/수정/삭제, 환불 연결, 휴지통, 암호화 백업·복원, CSV, Calendar/Notion 연동, 오프라인 재시도, 앱 잠금, 금액 숨김, 1×1·2×1 홈 위젯.

### 주요 3.0 신규·변경 파일
- **문서**: `PRD.md`, `CHANGELOG.md`, `HANDOFF.md`, `docs/ssm-3.0/ARCHITECTURE.md`
- **신규 코드**: `PixelCatSprites.java`, `TerrainEngine.java`, `SsmGameEngine.java`, `MountainSceneView.java`, `CampSceneView.java`, `RewardChestDialog.java`, `ic_nav_adventure.xml`
- **수정 코드**: `TransactionDb.java` (`DB_VERSION 4 → 5`, 기존 금융 테이블 무변경·게임 테이블 4종만 추가), `LedgerSnapshot.java`, `LedgerUi.java`, `LedgerCharts.java`, `SsmWelcome.java`, `SsmHaptics.java`, `MainActivity.java`, `app/build.gradle` (`versionCode 30`, `versionName '3.0.0'`), `styles.xml`, 위젯 드로어블 3종
- **신규 테스트**: `TerrainAndGameEngineTest.java` (단위 6건), `GameEngineInstrumentedTest.java` (실기기 DB/원장/상점/월드 1건)

---

## 3. 발견·해결한 오류

| # | 발견 시점 | 원인 | 해결 | 검증 |
|---|---|---|---|---|
| 1 | 3.0 1차 Lint | `ic_ssm_app` 미사용 및 `setText` 문자열 연결 2건 | 홈 헤더에 `ic_ssm_app` 적용, `String.format` 변수 분리 | **Lint 0 오류 PASS** |
| 2 | 3.0 1차 실기기 계측 | `LedgerSnapshot.load`의 읽기 트랜잭션이 닫히기 전에 `SsmGameEngine.loadProfile`이 쓰기 DB를 열어 `SQLiteDatabaseLockedException` 발생 | `LedgerSnapshot` 트랜잭션 종료 후 `SsmGameEngine.loadProfile` 호출 + 읽기 전용 DB 조회로 변경 | **실기기 31/31 PASS** |

---

## 4. 실제 실행 테스트 및 빌드 결과 (최종 수정본 기준)

| 구분 | 항목 | 결과 | 상세 |
|---|---|---|---|
| **PASS** | Gradle 단위 테스트 (`testDebugUnitTest`) | **43/43 PASS** | `CoreLogicTest` 9, `IntegrationSyncTest` 5, `NotificationParserTest` 18, `SpringPhysicsTest` 5, `TerrainAndGameEngineTest` 6 (skipped 0, failures 0, errors 0) |
| **PASS** | 독립 핵심 로직 QA (`qa/CoreLogicQa.java`) | **11/11 PASS** | 파서·ID·분류·재시도 검증 |
| **PASS** | Android Lint (`lintDebug`) | **PASS** | `warningsAsErrors = true`, `abortOnError = true` 기준 0 warnings / 0 errors |
| **PASS** | 빌드 산출물 (`assembleDebug`, `assembleRelease`, `bundleRelease`) | **PASS** | `app-debug.apk` (2.9M, SHA-256 `47424f8e104a72294e211ef2f876c86c6418df0d2765749f289787916708b8e0`), `app-release-unsigned.apk` (288K, SHA-256 `750dd593d0910295628dddaacfc5619e80fd723a92ae5f903602158f5a04b4f6`), `app-release.aab` (255K, SHA-256 `5a6ddb501d8748146b5ea01ee7a92bee79c2f8748ccf63c433c65fdf538e1515`) |
| **PASS** | 실기기 계측 회귀 테스트 (`com.ssm.app.renewalqa` on Galaxy S25+ SM_S936N) | **31/31 PASS** | `GameEngineInstrumentedTest` 1, `LedgerBackupInstrumentedTest` 9, `LedgerMigrationInstrumentedTest` 2 (v3→v5 181건 보존), `MainActivityUiTest` 7, `TransactionFlowInstrumentedTest` 12 (56.79s) |
| **PASS** | 실기기 시각 검수 (`com.ssm.app.renewalqa` on SM_S936N) | **3/3 핵심 화면 PASS** | 웰컴(8비트 픽셀 씀냥이·산길), 홈(10레이어 2.5D 지출 산맥·씀냥이·보상 상자·5탭 독), 모험(레벨/XP·캠핑 쉼터·미션·10개 월드 지도) 육안 검수 완료 |
| **NOT RUN** | GitHub `ssm2` 원격 push | **인증 필요** | 터미널에서 `git push -u ssm2 main renewal/commercial-20261208 renewal/ssm-3.0-cheese-cat` 실행 필요 |
| **NOT RUN** | 실제 개인용 `com.ssm.app` (`2.0.1 → 3.0.0`) 업데이트 & 181건 대조 | **승인 대기** | 실제 개인 거래 보호를 위해 사용자 승인 후 진행 |
| **NOT RUN** | 사운드 효과음/배경음, 다크모드 전용 테마, 월간 산행 결산 전용 지도 화면, 10개 월드별 개별 랜드마크 픽셀 오브젝트 고도화 | **후속 Phase 5–6 범위** | 집에서 이어서 확장 예정 |

---

## 5. 기술적 한계 및 다음 작업 순서

### 기술적 한계 / 참고 사항
- PRD에 언급된 고양이 레퍼런스 이미지 2장과 모바일 앱 레퍼런스 이미지는 채팅에 첨부되지 않아, PRD 텍스트 사양 기반으로 1차 오리지널 `24×24` 치즈냥이 스프라이트를 제작했습니다. 집에서 레퍼런스 이미지를 첨부해 주시면 스프라이트 픽셀을 정밀 튜닝할 수 있습니다.
- 빌드 도구(JDK 17, Android SDK 36, Gradle 캐시, ADB)는 현재 이 맥의 `/tmp/sseum-devtools`와 `/tmp/sseum-adb.cdyjrt`에 위치합니다. 집 컴퓨터에서는 JDK 17 + Android SDK 36 설치 후 `./gradlew testDebugUnitTest lintDebug assembleDebug`로 동일하게 빌드할 수 있습니다.

### 다음 작업 순서
1. **지금 이 맥 터미널에서 `ssm2`로 push 백업**:
   `git push -u ssm2 main renewal/commercial-20261208 renewal/ssm-3.0-cheese-cat`
2. **집 컴퓨터에서 클론 및 브랜치 체크아웃**:
   `git clone https://github.com/tjqmf14-source/ssm2.git && cd ssm2 && git checkout renewal/ssm-3.0-cheese-cat`
3. **고도화 이어가기**:
   - 레퍼런스 이미지 기반 `PixelCatSprites` 정밀 튜닝 및 추가 행동(그루밍·하품·미끄러짐) 확장
   - 월간 산행 결산 전용 화면, 카테고리별 예산, 사운드(기본 OFF), 다크모드 전용 팔레트 추가
   - 실기기 `com.ssm.app` 안전 업데이트(전/후 181건 SHA-256 대조) 및 최종 QA 후 `main` 반영
