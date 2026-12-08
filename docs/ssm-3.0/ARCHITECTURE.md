# 씀(SSM) 3.0 아키텍처 및 데이터 모델

## 모듈 구조
- **Finance Core (기존 보존)**: `Transaction`, `TransactionDb`, `TransactionRepository`, `TransactionId`, `NotificationParser`, `PaymentNotificationListener`, `CategoryClassifier`, `LedgerBackup`, `LedgerPreferences`, `SecretStore`, `IntegrationSettings`, `CalendarSync`, `NotionSync`, `SyncCoordinator`, `SyncJobService`, `AppUnlock`, `PrivateDialogs`
- **Terrain & Budget Engine (3.0 신규)**: `TerrainEngine` — 실제 일별 지출 집계, 일일/월간 가중 소비 지표(60/40), 경사 vs 감정 상태 분리, 지형 좌표 생성
- **Sprite & 2.5D Scene Renderer (3.0 신규)**: `PixelCatSprites` (24×24 Nearest-Neighbor 비트맵 아틀라스 + 장비 오버레이), `MountainSceneView` (10레이어 2.5D 패럴랙스 + 자이로스코프 + 시간대 + 터치 탐색/쓰다듬기), `CampSceneView` (캠핑 쉼터 픽셀 장면)
- **Game / Reward / Mission / Inventory Engine (3.0 신규)**: `SsmGameEngine` — SQLite v5 테이블(`player_profile`, `reward_ledger`, `game_inventory`, `game_equipped`), 멱등 보상 원장, 레벨업 공식, 10개 지역, 미션·업적, 꾸미기 상점
- **Motion Engine (기존 2.1 승계)**: `SpringPhysics`, `SpringAnimator`, `SsmHaptics`, `PhysicsScrollView`, `SwipePagerLayout`
- **Widgets**: `SsmWidgetHelper`, `SsmWidgetSmallProvider` (1×1), `SsmWidgetWideProvider` (2×1)

## DB 마이그레이션 전략 (v4 → v5)
- 기존 금융 테이블(`transactions`, `notification_events`, `edit_history`, `merchant_rules`, `sync_targets`, `delete_queue`, `budgets`, `custom_categories`)은 **단 1바이트도 변경·삭제하지 않음**.
- `onUpgrade(oldVersion < 5)`에서 게임 전용 테이블 4종만 추가 생성하며, 게임 로직은 금융 원본 테이블을 **읽기 전용**으로만 참조함.
