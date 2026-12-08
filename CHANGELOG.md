# Changelog — 씀 (SSM)

## 3.0.0 (`renewal/ssm-3.0-cheese-cat`) — 2026-12-08
- **씀 3.0 — 치즈냥이의 소비 산행** 전면 리뉴얼 및 풀블리드 홈·레퍼런스 치즈냥이 개편:
  - `PixelCatSprites`: 첨부 레퍼런스 이미지 2장 기반 순수 8비트 `24×20` 통통한 식빵 치즈태비 `씀냥이`(15개 포즈 + 대칭 `:3` 표정·핑크 볼터치·짧은 네 다리·줄무늬 꼬리 + 모자/스카프/배낭 장비 오버레이 + 코인/보상상자/텐트/모닥불/나비), Nearest-Neighbor 정수 배율 렌더링. 정상 깃발 제거.
  - `MountainSceneView` & 풀블리드 홈 개편: 박스 카드 경계를 제거하고 화면 상단 약 68%를 풀블리드 2.5D 게임 월드로 구성, 투명 하늘 플로팅 HUD 적용, 가우시안 보간 기반 부드러운 지출 산맥 위를 치즈냥이가 좌우 반전하며 자율 산책/등반/점프/쓰다듬기 반응. 월 예산·소비 리더보드는 `분석` 탭으로 재배치.
  - `SsmGameEngine` & SQLite v4→v5 마이그레이션: 기존 금융 테이블 무변경 보존, `player_profile`·`reward_ledger`(멱등 중복 방지)·`game_inventory`·`game_equipped` 추가, 레벨 공식(`100 + 50*(Lv-1)`), 10개 모험 지역, 꾸미기 상점, 미션·업적.
  - `CampSceneView` & `RewardChestDialog`: 치즈냥이의 캠핑 쉼터(취침 `Z`·반딧불이) 및 스프링 기반 보상 상자 개봉 연출.
  - 5탭 내비게이션(`홈 · 거래 · 분석 · 모험 · 설정`), 웜 크림·포레스트 그린·치즈 오렌지 3.0 디자인 토큰 통합, 게임/모션 설정(고정비·자이로·햅틱·최소화 모드).
  - 단위 테스트 43/43, 독립 `CoreLogicQa` 11/11, Android Lint 0 오류, Galaxy S25+ 계측 회귀 테스트 31/31 및 5개 핵심 화면 실기기 시각 검수 통과.

## 2.1.0 (`renewal/commercial-20261208`, commit `5e8534c`) — 2026-12-08
- 기록 엔진(DB v4, 중복 확인함, 환불 원결제 연결, 수정 이력, 휴지통), 암호화 백업·복원, CSV 내보내기, 명시적 Calendar/Notion 연동, 1×1·2×1 홈 화면 위젯, 120Hz `Choreographer` iOS 스타일 스프링 물리 모션 시스템(`SpringPhysics`, `SpringAnimator`, `PhysicsScrollView`, `SwipePagerLayout`, `SsmHaptics`).

## 2.0.1 (`main`, commit `72960a1`)
- 결제/입금 알림 자동 감지, 로컬 SQLite 저장, 수동 추가/수정/삭제, Calendar/Notion 연동 및 회귀 QA 통과.
