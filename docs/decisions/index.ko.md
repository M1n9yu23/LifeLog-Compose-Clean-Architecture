# 설계 결정 기록

LifeLog에서 되돌리기 어려운 결정을 [MADR](https://adr.github.io/madr/) 형식으로 남긴 목록입니다.
새 기록은 다음 번호로 추가합니다. 승인된 기록은 고치지 않고, 결정이 바뀌면 이전 기록을 대체하는
새 기록을 씁니다.

기록마다 영어판(`NNNN-*.md`)이 있고, 영어 목록은 [index.md](index.md)에 있습니다.

| ID   | 제목                                                                                                         | 상태     | 날짜       |
| ---- | ------------------------------------------------------------------------------------------------------------ | -------- | ---------- |
| 0001 | [기능 단위 모듈 분리와 인프라 전용 core](0001-feature-based-modules-with-infrastructure-only-core.ko.md)        | accepted | 2026-11-29 |
| 0002 | [예상 가능한 실패는 `Outcome`으로 반환](0002-typed-errors-with-outcome.ko.md)                                    | accepted | 2026-11-29 |
| 0003 | [단발성 UI 이벤트를 State로 처리](0003-one-off-ui-events-as-state.ko.md)                                         | accepted | 2026-11-29 |
| 0004 | [기록 화면 다섯 개를 `journal` 기능 하나로 유지](0004-journal-as-a-single-feature.ko.md)                         | accepted | 2026-11-29 |
| 0005 | [Navigation 2를 유지하고 기능별 그래프 함수로 등록](0005-keep-navigation-2.ko.md)                                | accepted | 2026-11-29 |
| 0006 | [Google ID 토큰은 `toString`을 가린 value class로 전달](0006-google-id-token-type-in-auth-api.ko.md)             | accepted | 2026-11-29 |
