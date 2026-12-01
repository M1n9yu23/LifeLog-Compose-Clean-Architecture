---
status: accepted
date: 2026-11-29
---

# 기록 화면 다섯 개를 `journal` 기능 하나로 유지

## 배경과 문제

v1.0에서는 홈 목록, 캘린더, 무드 통계, 사진 갤러리, 에디터가 각각 기능 모듈(`home`, `calendar`,
`mood`, `photo`, `memo`)이었습니다. 그런데 다섯 모듈 모두 같은 행을 읽고 썼습니다. DB에는
테이블이 하나뿐이었고, 화면마다 같은 기록을 다르게 보여 줄 뿐이었습니다. 무드를 아이콘, 라벨,
색으로 바꾸는 코드는 여섯 군데에 복사돼 있었습니다.

기능을 `api`와 `impl`로 나누기로 한 지금(ADR 0001), 탭마다 기능을 따로 둘지 journal 하나로
둘지 정해야 했습니다.

## 결정 요인

- 하나의 애그리거트(무드, 날짜, 사진을 가진 기록)는 스키마, 동기화, 검색 인덱스의 주인이
  하나여야 함
- 무드 목록은 한 번 정의하고 한 곳에서 표현해야 함
- 기능의 `api`는 데이터 접근 계층이 아니라 작은 계약이어야 함

## 검토한 선택지

- 공유 journal 데이터 기능 위에 탭마다 기능 하나(`home`, `calendar`, `mood`, `gallery`,
  `editor`).
- 화면마다 패키지를 둔 `feature:journal` 하나.

## 결정

화면마다 패키지를 둔 `feature:journal` 하나로 가기로 했습니다. 탭별로 나누면 공유 데이터
기능의 `api`가 기록 모델과 저장소 전체(날짜·월별 조회, 무드별 개수, 사진 목록, 검색, 저장,
삭제)를 다섯 곳에 공개해야 합니다. 그러면 `api`가 사실상 저장소가 되고, 화면에 조회가 하나
필요할 때마다 공개 계약이 바뀝니다.

- `journal:impl:domain`: `JournalEntry`, `JournalEntryDraft`, `Mood`(14개, 각각 `MoodTone`을
  가짐), `JournalEntryRepository` 인터페이스.
- `journal:impl:data`: `journal.db`, hanfts 검색 인덱스, Firestore 데이터 소스, 동기화 엔진.
- `journal:impl:presentation`: 화면마다 패키지 하나(`home`, `calendar`, `mood`, `gallery`,
  `editor`, `camera`)와 화면들이 같이 쓰는 `component` 패키지(`EntryCard`, 무드 배지와 아이콘,
  캘린더 탭과 에디터 날짜 대화상자가 함께 쓰는 월 그리드). 무드를 아이콘, 라벨, 톤 색으로 바꾸는
  곳은 `MoodPresentation.kt` 한 곳입니다.
- `journal:api`에는 다른 기능이 쓰는 것만 둡니다. 라우트(`JournalRoute`)와, settings가 로그인과
  로그아웃 때 쓰는 계약 두 개(`JournalCommands`, `JournalSyncScheduler`)입니다. 공개 모델은
  없습니다.

### 결과

좋은 점

- 스키마, 동기화, 검색 인덱스의 주인이 하나이고 함께 바뀝니다.
- 무드 매핑이 여섯 곳이 아니라 한 곳에 있고, 캘린더 그리드는 core에 컴포넌트를 새로 만들지
  않고도 같이 씁니다.
- journal의 공개 범위가 라우트와 계약 두 개뿐이라, settings는 그 밖의 것에 의존하지 않습니다.

나쁜 점

- `journal:impl:presentation`이 가장 큰 모듈(화면 여섯 개와 ViewModel 테스트)이라, 화면 하나만
  고쳐도 전부 다시 컴파일됩니다.

나중에 어떤 화면이 기록이 아닌 자기 데이터를 갖게 되면, 그때 별도 기능으로 떼어 낼 수
있습니다.

## 참고

여기서 따른 모듈 규칙은 ADR 0001에 있습니다.
