# 씀 가계부 (SSM) 작업 인수인계 문서 (HANDOFF)

> **2026-12-09 최신 작업:** 3.3.0 몬스터 30종·중간보스 10종·보스 10종·레이드 용 도트 개편, 전설 힐러 루미아와 몬스터 도감 추가. USB 개인 앱 업데이트·거래 181건 내용 지문 일치, 단위 87건·실기기 41건 통과. GitHub 이어하기 브랜치는 `ssm2/renewal/ssm-3.0-cheese-cat`입니다. [최신 검증 기록](docs/implementation/monster-overhaul-result.md), [3.2 검증 기록](docs/implementation/idle-moments-result.md). 아래는 이전 3.0 작업 당시 기록입니다.


## 집에서 이어하기 — 3.3.0

```sh
git clone --branch renewal/ssm-3.0-cheese-cat https://github.com/tjqmf14-source/ssm2.git
cd ssm2
```

이미 클론해 두었다면 해당 저장소에서 `git fetch origin`, `git switch renewal/ssm-3.0-cheese-cat`, `git pull --ff-only`를 순서대로 실행합니다. 이 저장소의 기본 `main`은 예전 버전이므로 작업 브랜치를 확인하세요.

- JDK 17, Android SDK 36 필요. 이 맥의 `/tmp/sseum-devtools`는 로컬 개발 도구 경로이며 집 컴퓨터에서는 새 환경의 SDK 경로를 사용합니다.
- 실행 확인: `./gradlew testDebugUnitTest assembleDebug`. 단위 87건·실기기 41건 검증 기록은 아래 최신 문서 참고.
- `./gradlew lintDebug`는 기존 Lint 17건 때문에 실패합니다. 다음 정리 작업 대상으로 남아 있습니다.
- 계측 테스트는 DB를 지우므로 반드시 검수 전용 `-PssmApplicationId=com.ssm.app.momentsqa` 옵션으로 빌드·실행합니다.
- 개인 휴대폰은 동일 서명으로 3.3.0 설치 완료, 거래 181건 내용 지문 보존 확인. 서명 키와 개인 앱 데이터 사본은 GitHub가 아닌 이 맥의 보호된 로컬 보관 경로에 있습니다.
- 최신 기능: 거래 도트 아이콘, 공격 모션, 오프라인 사건 리플레이, 3칸 유물 회로, 스테이지 잡몹 30종·중간/최종보스 각10종·레이드 용, 전설 힐러 루미아, 몬스터 도감.

---


- **최종 갱신 시각**: 2026-12-08 17:43 KST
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

- **완료된 단계**: Phase 0 (기준선 보존) → Phase 1 (8비트 픽셀 아트·팔레트) → Phase 2 (실제 DB 지출 산맥·레퍼런스 기반 통통한 식빵 치즈냥이 스프라이트·풀블리드 홈 개편) → Phase 3 (10레이어 2.5D 패럴랙스·자이로·시간대·자율 산책/등반·iOS 스프링 물리 모션·햅틱) → Phase 4 (SQLite v5 게임 원장·멱등 `RewardLedger`·레벨업·10개 월드·꾸미기 상점·캠핑 쉼터·보상 상자) → Phase 5 1차 (5탭 `홈·거래·분석·모험·설정` 통합, 분석 탭 예산/리더보드 재배치, 게임/모션 설정).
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
| 3 | 3.0 2차 풀블리드 홈 개편 계측 | 상단 HUD 스페이서 `new View(this)`가 `WRAP_CONTENT`로 스테이지 전체 높이를 차지해 `이번 달 순소비`가 클리핑됨, 예산 카드의 `"설정"` 버튼이 하단 `"설정"` 탭 탐색과 충돌 | 스페이서에 `height=1px` 명시, 예산 버튼 텍스트를 `"예산 설정"`/`"예산 변경"`으로 명확화 | **실기기 31/31 PASS** |
| 4 | 3.0 2차 실기기 시각 검수 | 미래 날짜를 가우시안 커널에서 제외해 오늘 경계에 직각 절벽 발생, `SLEEP` 포즈의 `Z`가 `I`자처럼 보임, 하단 풀숲이 막대처럼 보임 | 미래 날짜를 평원 기준 높이(`0.16f`)로 포함해 부드러운 완만 곡선 구현, `Z` 픽셀 대각선 보정, 하단 풀숲·들꽃 픽셀 다듬기 | **실기기 시각 검수 + 31/31 PASS** |

---

## 4. 실제 실행 테스트 및 빌드 결과 (최종 수정본 기준)

| 구분 | 항목 | 결과 | 상세 |
|---|---|---|---|
| **PASS** | Gradle 단위 테스트 (`testDebugUnitTest`) | **43/43 PASS** | `CoreLogicTest` 9, `IntegrationSyncTest` 5, `NotificationParserTest` 18, `SpringPhysicsTest` 5, `TerrainAndGameEngineTest` 6 (skipped 0, failures 0, errors 0) |
| **PASS** | 독립 핵심 로직 QA (`qa/CoreLogicQa.java`) | **11/11 PASS** | 파서·ID·분류·재시도 검증 |
| **PASS** | Android Lint (`lintDebug`) | **PASS** | `warningsAsErrors = true`, `abortOnError = true` 기준 0 warnings / 0 errors |
| **PASS** | 빌드 산출물 (`assembleDebug`, `assembleRelease`, `bundleRelease`) | **PASS** | `app-debug.apk` (SHA-256 `2dff46f7ba31db26f4b04126838c41326c66621cf0548f608d547bb9fd8851b9`), `app-release-unsigned.apk` (SHA-256 `a03b299d2228c69dacfef341ae5e7de1b9eaea417d5f56e767f3963c451670a3`), `app-release.aab` (SHA-256 `e7673633e10c1fa8709c13641ea9d90f3f91fe3b30075f9e5ff73f2675b75d9a`) |
| **PASS** | 실기기 계측 회귀 테스트 (`com.ssm.app.renewalqa` on Galaxy S25+ SM_S936N) | **31/31 PASS** | `GameEngineInstrumentedTest` 1, `LedgerBackupInstrumentedTest` 9, `LedgerMigrationInstrumentedTest` 2 (v3→v5 181건 보존), `MainActivityUiTest` 7, `TransactionFlowInstrumentedTest` 12 (57.95s) |
| **PASS** | 실기기 시각 검수 (`com.ssm.app.renewalqa` on SM_S936N) | **6/6 핵심 화면·시나리오 PASS** | 웰컴, 풀블리드 횡스크롤 모험 홈(5단계 실시간 하늘·부드러운 꼬리·소나무/활엽수/덤불/버섯/표지판/들꽃/입체 구름/나비), 동물 친구(다람쥐) 만남 + 픽셀 이모지 말풍선(`♪ ! ♥`), 보상 상자 꾸미기(`새싹 잎사귀`) 직접 획득 및 바로 착용, 분석, 모험 육안 검수 완료 |
| **NOT RUN** | GitHub `ssm2` 원격 push | **인증 필요** | 터미널에서 `git push -u ssm2 main renewal/commercial-20261208 renewal/ssm-3.0-cheese-cat` 실행 필요 |
| **NOT RUN** | 실제 개인용 `com.ssm.app` (`2.0.1 → 3.0.0`) 업데이트 & 181건 대조 | **승인 대기** | 실제 개인 거래 보호를 위해 사용자 승인 후 진행 |
| **NOT RUN** | 사운드 효과음/배경음, 다크모드 전용 테마, 월간 산행 결산 전용 지도 화면, 10개 월드별 개별 랜드마크 픽셀 오브젝트 고도화 | **후속 Phase 5–6 범위** | 집에서 이어서 확장 예정 |

---

## 5. 기술적 한계 및 다음 작업 순서

### 기술적 한계 / 참고 사항
- 사용자가 첨부한 픽셀 고양이 레퍼런스 이미지 2장(통통한 식빵 실루엣·핑크 볼터치·`:3` 표정 + 치즈태비 주황 털/줄무늬)을 `24×20` 순수 8비트 픽셀 스프라이트(`PixelCatSprites.java`)로 반영 완료했습니다.
- 빌드 도구(JDK 17, Android SDK 36, Gradle 캐시, ADB)는 현재 이 맥의 `/tmp/sseum-devtools`와 `/tmp/sseum-adb.cdyjrt`에 위치합니다. 집 컴퓨터에서는 JDK 17 + Android SDK 36 설치 후 `./gradlew testDebugUnitTest lintDebug assembleDebug`로 동일하게 빌드할 수 있습니다.

### 다음 작업 순서
1. **지금 이 맥 터미널에서 `ssm2`로 push 백업**:
   `git push -u ssm2 main renewal/commercial-20261208 renewal/ssm-3.0-cheese-cat`
2. **집 컴퓨터에서 클론 및 브랜치 체크아웃**:
   `git clone https://github.com/tjqmf14-source/ssm2.git && cd ssm2 && git checkout renewal/ssm-3.0-cheese-cat`
3. **고도화 이어가기**:
   - 추가 캐릭터 행동(그루밍·하품·미끄러짐) 및 10개 월드별 고유 랜드마크 픽셀 오브젝트 확장
   - 월간 산행 결산 전용 화면, 카테고리별 예산, 사운드(기본 OFF), 다크모드 전용 팔레트 추가
   - 실기기 `com.ssm.app` 안전 업데이트(전/후 181건 SHA-256 대조) 및 최종 QA 후 `main` 반영
