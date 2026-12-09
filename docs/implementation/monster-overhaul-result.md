# 씀 3.3.0 몬스터·힐러 개편 — 2026-12-09

- 스테이지별 고유 잡몹 30종, 5웨이브 중간보스 10종, 10웨이브 보스 10종. 고유 4프레임 도트와 개별 실루엣·갑주·색조. 레이드 용은 112×88 전용 비늘/날개막/갈비 갑주/가슴 핵으로 재제작.
- 5웨이브는 1체 중간보스 격파 후 6웨이브 진행. 다음 스테이지 해금은 최종보스만 가능. 지상/공중 공격 영역 유지, 첫 스테이지는 지상만 출현.
- 전설 성수 월광 기린 루미아: 첫 중간보스 격파로 영입. 빈 슬롯일 때만 자동 편성, 기존 동행 보존. 적 타깃 없이도 살아 있는 냥이가 HP 75% 이하이면 8초마다 최대 HP 22~30% 회복. 회복 상한, KO 방지, 장착 변경에 의한 쿨다운 초기화 방지.
- 모험 → 도감 → 몬스터 도감: 미해금 스테이지 포함 전원 미리보기. 전설 성수 도감에는 총 5종, 일반 동물 포함 총 105종.
- 단위 테스트 87건 통과. 별도 검수 앱 `com.ssm.app.momentsqa`에서 전체 실기기 41건 통과. 첫 실기기 재검수 중 UiAutomation DeadObjectException으로 종료된 실행은 성공에 포함하지 않고, 독립 재실행의 완료 결과를 사용함.
- 실제 Android Canvas의 최종보스+힐/레이드 용 장면을 생성하고 화면 겹침·잘림 확인. 레이드 중 일반 전투 적과 HUD는 보존한 채 잠시 숨겨 용을 강조.
- 디버그 APK 빌드 성공. 기존 Lint 17건은 남아 있으며 이번 개편의 추가 Lint는 없음.
- USB 개인 앱 `com.ssm.app`을 같은 서명으로 versionCode 33 / 3.3.0 업데이트. 실행 프로세스 fatal 예외 없음.
- 거래 181건의 전체 내용 지문이 전후 동일: bd710082830f26d1c6f7b377080fdd6629a9eb377f269106c67c4ff4a056b332.
- 앱 데이터·기존 APK 사본은 `/Users/imac/.codex/backups/ssm/20261209-131202-monster-upgrade` 보관. 이번 검수 앱은 완료 후 제거. 개인용 앱 삭제·초기화 없음.
- 집에서 이어갈 GitHub 백업 브랜치는 `renewal/ssm-3.0-cheese-cat`이며 진입 방법은 최상위 `HANDOFF.md` 참고.

도안: `docs/monster-overhaul-2026-12-09/{mobs,bosses,raid}.png`.
기록: `app/build/reports/monster-device-tests.txt`.
실기기 렌더: `app/build/reports/monster-{bestiary,battle-scene,raid-scene}.png`.
