# Stash Android

> 저장은 1탭, 정리는 앱이, 검색은 AI가.

나중에 다시 보고 싶은 유튜브 쇼츠를 공유 버튼으로 저장하면, 한 줄 요약과 카테고리를 붙여 보관하는 Android 앱이에요.

**상태: 개발 중인 프로토타입이에요.** 화면과 저장 기능, 검색 코드는 있지만 자동 요약과 AI 검색은 이 레포만으로는 동작하지 않아요. 이유는 [지금 안 되는 것](#지금-안-되는-것)에 적었어요. 스토어에는 올라가 있지 않아요.

같은 앱의 iPhone 버전은 [stash-ios](https://github.com/kangraemin/stash-ios), 요약 서버는 [stash-server](https://github.com/kangraemin/stash-server)예요.

## 이런 앱이에요

1. 유튜브에서 "10분 파스타" 쇼츠를 보다가 **공유 → Stash**를 눌러요.
2. 앱이 영상 제목과 썸네일, 자막을 가져와요.
3. 자막을 한 줄로 요약하고 맛집·운동·꿀팁·제품·여행·음악·기타 중 하나로 나눠요.
4. 나중에 카테고리로 거르거나 검색해서 찾고, 누르면 유튜브로 돌아가요.

| 화면 | 하는 일 |
|---|---|
| 홈 | 저장한 쇼츠 카드, 카테고리 필터 |
| 검색 | 단어가 맞는 결과를 먼저, 뜻이 비슷한 결과를 뒤에 |
| 상세 | 요약 보기, 원본 열기, 삭제 |
| 설정 | 라이트·다크·시스템 테마, 전체 삭제 |
| 프리미엄 | 하루 3건인 무료 요약 한도를 없애는 구독 화면 |

## 눈여겨볼 부분

### 공유 창은 바로 닫히고, 나머지는 뒤에서

공유를 받으면 주소만 먼저 저장하고 창을 닫아요. 오래 걸리는 일은 WorkManager(앱을 닫아도 이어지는 Android 작업 관리자)에 순서대로 맡기도록 짰어요.

```mermaid
flowchart LR
  Share[공유] --> Save[(Room 저장)]
  Save --> Meta[제목·썸네일]
  Meta --> Script[자막]
  Script --> Sum[요약·카테고리]
  Sum --> Embed[뜻 숫자로 바꾸기]
```

자막이 없거나 요약에 실패해도 다음 단계로 넘어가고, 그 쇼츠는 "기타"로 남아요.

→ [ShareActivity.kt](app/src/main/java/com/kangraemin/stash/share/ShareActivity.kt), [TranscriptWorker.kt](app/src/main/java/com/kangraemin/stash/share/TranscriptWorker.kt)

### 검색은 휴대폰 안에서

문장을 숫자 목록(임베딩)으로 바꿔 뜻이 가까운 것을 찾는 검색을 서버 없이 하도록 만들었어요. 단어를 쪼개는 토크나이저부터 ONNX Runtime 실행, 평균 내기, 유사도 계산까지 Kotlin으로 직접 짰어요. AI 검색이 실패해도 단어 검색 결과는 그대로 보여줘요.

→ [TextEmbeddingService.kt](app/src/main/java/com/kangraemin/stash/ml/embedding/TextEmbeddingService.kt), [BasicTokenizer.kt](app/src/main/java/com/kangraemin/stash/ml/embedding/BasicTokenizer.kt), [SearchPresenter.kt](app/src/main/java/com/kangraemin/stash/features/search/SearchPresenter.kt)

### 화면과 로직 나누기

화면마다 상태와 이벤트를 정해두고, 로직은 Presenter에, 그리는 일은 Compose 함수에 맡겨요. Slack이 만든 [Circuit](https://github.com/slackhq/circuit)을 썼어요. 덕분에 화면을 띄우지 않고 로직만 테스트할 수 있어요.

→ [HomePresenter.kt](app/src/main/java/com/kangraemin/stash/features/home/HomePresenter.kt)

## 지금 안 되는 것

- **자동 처리 연결이 빠져 있어요.** 제목·자막·요약 작업은 Hilt로 만든 Worker인데, 앱에 이를 만들어 줄 `HiltWorkerFactory` 설정이 없어요. 이 설정을 넣기 전에는 공유한 쇼츠가 주소만 저장돼요.
- **AI 모델 파일이 없어요.** `all-MiniLM-L6-v2.onnx`와 `vocab.txt`를 `app/src/main/assets/`에 직접 넣어야 뜻으로 찾는 검색이 돼요. 없으면 단어 검색만 해요.
- **요약 서버 주소가 응답하지 않아요.** `app/build.gradle.kts`에 적힌 기본 주소는 2026-12-25에 확인했을 때 404였어요. [stash-server](https://github.com/kangraemin/stash-server)를 직접 띄우고 `SUMMARIZE_API_URL`을 바꿔야 해요.
- **카테고리 이름이 서버와 달라요.** 서버는 `맛집`처럼 한글로 답하는데 앱은 `FOOD` 같은 영문 이름으로 비교해요. 그래서 요약이 돼도 카드에는 모두 "기타"로 보이고, 카테고리로 걸러도 나오지 않아요.
- **쇼츠만 저장돼요.** 인스타그램, 네이버 지도, 쿠팡 주소를 구분하고 여는 코드는 있지만 공유 단계에서 쇼츠가 아니면 받지 않아요.

뜻으로 찾는 검색은 휴대폰 안에서 하지만, 요약할 때는 자막과 무작위로 만든 기기 구분 값을 요약 서버로 보내요.

## 실행하기

JDK 17과 Android SDK 35가 필요해요. Android 8.0(API 26) 이상에서 돌아가요.

```bash
./gradlew assembleDebug    # 디버그 앱 만들기
./gradlew test             # 단위 테스트
```

| 설정 | 위치 | 없으면 |
|---|---|---|
| `REVENUECAT_API_KEY` | Gradle 속성(`-P` 또는 `~/.gradle/gradle.properties`) | 구독 구매를 할 수 없어요 |
| `SUMMARIZE_API_URL` | `app/build.gradle.kts` | 요약이 되지 않아요 |

단위 테스트는 파일 13개에 101개가 있어요. 주소 구분, 원본 열기, 유사도 계산, 화면별 로직을 확인해요.

## 구조

```text
app/src/main/java/com/kangraemin/stash/
├── features/   화면 (home, search, detail, settings, premium)
├── share/      공유 받기와 뒤에서 도는 작업 4개
├── ml/         임베딩과 유사도 검색
├── domain/     모델, 주소 구분, 저장소 규칙
├── data/       Room 저장소, 설정, 하루 사용량
└── di/         Hilt 연결
```

Kotlin 2.0, Jetpack Compose, Circuit, Hilt, Room, WorkManager, ONNX Runtime, RevenueCat을 써요.

## 개발 문서

- [DEVELOPMENT_GUIDE.md](DEVELOPMENT_GUIDE.md): 규칙 모음의 시작점
- [ARCHITECTURE.md](docs/ARCHITECTURE.md), [CODING_CONVENTIONS.md](docs/CODING_CONVENTIONS.md), [COMPOSE_GUIDE.md](docs/COMPOSE_GUIDE.md), [TESTING.md](docs/TESTING.md), [UX_GUIDE.md](docs/UX_GUIDE.md), [PHASES.md](docs/PHASES.md)

문서에는 초기 계획이 섞여 있어서 코드와 다른 부분이 있어요.
