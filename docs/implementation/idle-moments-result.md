# 씀 3.2.0 구현·검증 결과 — 2026-12-09

- 오프라인 사건: 5분 이상 부재 시 5장면 사건 생성, 미수령 상태 영속 저장, 건너뛰기·기록·보상 없는 체험. 첫 3회 수령에 추가 유물 해금.
- 유물 연쇄: 3칸 순서형 회로, 6종 전용 도트 아이콘, 도토리·번개·불꽃·분신·회복. 1.5초 루트 쿨다운, 최대 3개 효과, 파생 공격은 재발동하지 않음, 지상/공중 영역 보존.
- 단위 테스트 80건 통과. 검수 전용 패키지 `com.ssm.app.momentsqa`에서 전체 계측 테스트 36건 통과, 추가 리플레이/회로 화면 검수 1건 통과. 실제 화면을 캡처해 배치 확인.
- 기존 GameEngineInstrumentedTest의 XP 입력 110을 현행 성장 공식의 Lv.1→2 기준 320으로 갱신. 금융·백업·마이그레이션·거래 흐름 회귀 테스트 통과.
- 디버그 APK 빌드 성공. Lint는 기존 17건으로 실패하며 이번 작업에서 추가된 Lint 항목은 없음.
- USB Galaxy S25+ (`R3CXC0M34RR`) 개인용 `com.ssm.app`을 동일 서명으로 `install -r`, versionCode 32 / versionName 3.2.0 설치·실행 확인. 실행 프로세스 AndroidRuntime의 fatal 예외 없음.
- 설치 전후 거래 **181건**의 모든 열 값을 정렬한 SHA-256이 동일함: `bd710082830f26d1c6f7b377080fdd6629a9eb377f269106c67c4ff4a056b332`.
- 앱 데이터 사본 및 설치 전 APK는 로컬 전용 `/Users/imac/.codex/backups/ssm/20261209-124059-idle-upgrade`에 보관. 개인 앱 삭제·데이터 초기화 없음. 이번에 만든 검수 패키지 2개는 검증 후 제거.
- 진입: **모험 → 쉼터 → 캠프 사건 기록 / 유물 연쇄 회로**. 바로 확인하려면 사건 기록의 **체험 리플레이** 사용.

실기기 결과: `app/build/reports/moments-device-tests.txt`, `moments-ui-tests.txt`.
화면: `app/build/reports/moments-replay.png`, `moments-circuit.png`.
