# 설계 결정 기록

LifeLog의 설계 결정 기록(ADR) 목록입니다. [MADR](https://adr.github.io/madr/) 형식을 따르며, 각
행은 결정 기록 하나로 연결됩니다. 새 결정은 다음 번호로 추가합니다. 승인된 기록은 수정하지 않는
이력이며, 결정이 바뀌면 이전 기록을 대체하는 새 ADR을 작성합니다.

모든 기록에는 영어판(`NNNN-*.md`)이 있습니다. 영어 목록은 [index.md](index.md)에 있습니다.

| ID   | 제목                                                                                                        | 상태     | 날짜       |
| ---- | ----------------------------------------------------------------------------------------------------------- | -------- | ---------- |
| 0001 | [기능 단위 모듈 분할과 인프라 전용 core](0001-feature-based-modules-with-infrastructure-only-core.ko.md)       | accepted | 2026-11-29 |
| 0002 | [예상 가능한 실패를 타입이 있는 `Outcome`으로 반환](0002-typed-errors-with-outcome.ko.md)                       | accepted | 2026-11-29 |
| 0003 | [단발성 UI 이벤트를 화면이 소비하고 비우는 State로 모델링](0003-one-off-ui-events-as-state.ko.md)               | accepted | 2026-11-29 |
| 0004 | [다섯 개의 기록 화면을 하나의 `journal` 기능으로 유지](0004-journal-as-a-single-feature.ko.md)                  | accepted | 2026-11-29 |
| 0005 | [타입 안전 라우트와 기능별 그래프 함수로 Navigation 2 유지](0005-keep-navigation-2.ko.md)                       | accepted | 2026-11-29 |
| 0006 | [Google ID 토큰을 마스킹된 value class로 auth api에 전달](0006-google-id-token-type-in-auth-api.ko.md)          | accepted | 2026-11-29 |
