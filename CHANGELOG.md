# Changelog — 씀 (SSM)

## 3.0.0 (`renewal/ssm-3.0-cheese-cat`) — 2026-12-08
- **씀 3.0 — 치즈냥이의 소비 산행** 전면 리뉴얼 프로토타입 및 핵심 시스템 구현:
  - `PixelCatSprites`: 순수 8비트 `24×24` 2D 픽셀아트 `씀냥이`(15개 포즈 + 모자/스카프/배낭 장비 오버레이 + 코인/보상상자/깃발/텐트/모닥불/나비), Nearest-Neighbor 정수 배율 렌더링.
  - `TerrainEngine`: 로컬 DB 실제 일별 지출 기반 산맥 좌표 생성, 60/40 일일·월간 가중 소비 지표, 지형 경사 vs 캐릭터 감정 상태 분리, 고정비·환불 계곡 처리.
  - `MountainSceneView`: 10레이어 2.5D 패럴랙스 산행 장면, 자이로스코프/기울기 패럴랙스, 시간대 변화, 씀냥이 터치 쓰다듬기, 날짜별 산길 스크럽 탐색 및 "오늘로 복귀".
  - `SsmGameEngine` & SQLite v4→v5 마이그레이션: 기존 금융 테이블 무변경 보존, `player_profile`·`reward_ledger`(멱등 중복 방지)·`game_inventory`·`game_equipped` 추가, 레벨 공식(`100 + 50*(Lv-1)`), 10개 모험 지역, 꾸미기 상점, 미션·업적.
  - `CampSceneView` & `RewardChestDialog`: 치즈냥이의 캠핑 쉼터 및 스프링 기반 보상 상자 개봉 연출.
  - 5탭 내비게이션(`홈 · 거래 · 분석 · 모험 · 설정`), 웜 크림·포레스트 그린·치즈 오렌지 3.0 디자인 토큰 통합, 게임/모션 설정(고정비·자이로·햅틱·최소화 모드).
  - 단위 테스트 43/43, 독립 `CoreLogicQa` 11/11, Android Lint 0 오류, Galaxy S25+ 계측 회귀 테스트 31/31 통과.

## 2.1.0 (`renewal/commercial-20261208`, commit `5e8534c`) — 2026-12-08
- 기록 엔진(DB v4, 중복 확인함, 환불 원결제 연결, 수정 이력, 휴지통), 암호화 백업·복원, CSV 내보내기, 명시적 Calendar/Notion 연동, 1×1·2×1 홈 화면 위젯, 120Hz `Choreographer` iOS 스타일 스프링 물리 모션 시스템(`SpringPhysics`, `SpringAnimator`, `PhysicsScrollView`, `SwipePagerLayout`, `SsmHaptics`).

## 2.0.1 (`main`, commit `72960a1`)
- 결제/입금 알림 자동 감지, 로컬 SQLite 저장, 수동 추가/수정/삭제, Calendar/Notion 연동 및 회귀 QA 통과.
