# build-logic

모든 모듈의 빌드 설정을 Gradle 컨벤션 플러그인으로 모아 둔 included build입니다. 모듈의 `build.gradle.kts`에는 플러그인 alias와 그 모듈만의 의존성만 남깁니다.

## 구조

```text
build-logic/
├── settings.gradle.kts              ← 루트의 gradle/libs.versions.toml을 "libs" 카탈로그로 연결
└── convention/
    ├── build.gradle.kts             ← 플러그인 등록 (id는 카탈로그의 [plugins]에서 읽음)
    └── src/main/kotlin/
        ├── JvmLibraryConventionPlugin.kt
        ├── AndroidLibraryConventionPlugin.kt
        ├── AndroidLibraryComposeConventionPlugin.kt
        ├── AndroidFeatureConventionPlugin.kt
        ├── AndroidApplicationConventionPlugin.kt
        ├── AndroidApplicationComposeConventionPlugin.kt
        ├── HiltConventionPlugin.kt
        ├── RoomConventionPlugin.kt
        └── com/bossmg/android/lifelog/convention/
            ├── ProjectExtensions.kt   ← libs, ROOT_PACKAGE, catalogVersion(), pathToPackageName()
            ├── KotlinJvm.kt           ← configureKotlin()
            ├── UnitTests.kt           ← configureUnitTests()
            └── InstrumentedTests.kt   ← configureInstrumentedTests()
```

루트 `settings.gradle.kts`가 `pluginManagement { includeBuild("build-logic") }`로 포함합니다. AGP·Kotlin·Compose·KSP·Room Gradle 플러그인은 `compileOnly`로만 의존하고, 실제 버전은 루트 빌드의 플러그인 선언(`build.gradle.kts`의 `apply false`)이 정합니다. `validatePlugins`는 경고도 실패로 처리합니다.

## 플러그인

id는 `lifelog.<이름>`, 카탈로그 alias는 `convention-<이름>`입니다. 모듈에서는 `alias(libs.plugins.convention.<이름>)`으로 적용합니다.

| id | alias | 적용하는 것 | 쓰는 모듈 |
|---|---|---|---|
| `lifelog.jvm.library` | `convention.jvm.library` | `kotlin.jvm`, serialization 컴파일러 플러그인, Java/Kotlin 타깃 17, 경로 기반 모듈 이름, 단위 테스트 구성, `kotlinx-coroutines-core` | `core:domain`, 모든 기능의 `api`와 `impl:domain` |
| `lifelog.android.library` | `convention.android.library` | `com.android.library`, serialization 플러그인, `namespace = pathToPackageName()`, compileSdk/compileSdkMinor/minSdk(카탈로그), Java/Kotlin 타깃 17, 단위·기기 테스트 구성, `kotlinx-coroutines-core` | `core:camera`, 기능의 `impl:data` |
| `lifelog.android.library.compose` | `convention.android.library.compose` | `android.library` + Compose 컴파일러 플러그인, `buildFeatures.compose`, Compose BOM, `ui`·`material3`·`ui-tooling-preview`(debug에 `ui-tooling`) | `core:presentation`, `core:designsystem` |
| `lifelog.android.feature` | `convention.android.feature` | `android.library.compose` + `hilt`, `core:presentation`·`core:designsystem`, `api(navigation-compose)`, `hilt-lifecycle-viewmodel-compose`, `lifecycle-viewmodel-compose`, `lifecycle-runtime-compose` | 기능의 `impl:presentation` |
| `lifelog.android.application` | `convention.android.application` | `com.android.application`, serialization 플러그인, `namespace`·`applicationId`(`com.bossmg.android.lifelog`), SDK 수준과 버전 코드/이름(카탈로그), `buildConfig`, release에서 R8 축소·리소스 축소, Java/Kotlin 타깃 17, 단위·기기 테스트 구성 | (`android.application.compose`가 적용) |
| `lifelog.android.application.compose` | `convention.android.application.compose` | `android.application` + Compose 컴파일러 플러그인, Compose BOM, `activity-compose`·`ui`·`material3`(debug에 `ui-tooling`·`ui-test-manifest`) | `:app` |
| `lifelog.hilt` | `convention.hilt` | KSP + `hilt-compiler`. JVM 모듈에는 `hilt-core`, Android 모듈에는 Hilt Gradle 플러그인과 `hilt-android` | `@Inject` 클래스나 Hilt 모듈이 있는 모듈 |
| `lifelog.room` | `convention.room` | Room Gradle 플러그인 + KSP, `room-runtime`·`room-compiler`, 스키마 디렉터리 `$projectDir/schemas`(커밋 대상) | 엔티티를 소유한 모듈(`feature:journal:impl:data`)만 |

Navigation 2를 쓰므로 기능은 `NavGraphBuilder` 확장 함수로 화면을 등록합니다. 그 시그니처에 `navigation-compose` 타입이 나오기 때문에 `android.feature`가 이를 `api`로 노출합니다.

## 공용 설정

- **프로젝트 값은 카탈로그에** — `gradle/libs.versions.toml`의 `[versions]`에 있는 `projectApplicationId`, `projectVersionCode`, `projectVersionName`, `projectCompileSdkVersion`(37), `projectCompileSdkMinorVersion`(1), `projectMinSdkVersion`(26), `projectTargetSdkVersion`(36)을 `catalogVersion()` / `catalogVersionInt()`로 읽습니다. 모듈은 SDK 수준을 하드코딩하지 않습니다.
- **namespace** — `pathToPackageName()`이 모듈 경로에서 만듭니다. `:feature:journal:impl:data` → `com.bossmg.android.lifelog.feature.journal.impl.data`.
- **Kotlin 모듈 이름** — `configureKotlin()`이 JVM 타깃 17과 함께 모듈 이름을 경로에서 만듭니다(`feature-journal-impl-data`). `api`, `data`, `domain`, `presentation`처럼 이름이 같은 모듈이 여럿이라, 기본 이름을 쓰면 앱 패키징 때 `META-INF/<name>.kotlin_module`이 충돌합니다.
- **단위 테스트** — `configureUnitTests()`가 JUnit Platform을 켜고 JUnit BOM·`junit-jupiter`·`junit-platform-launcher`, AssertK, Turbine, `kotlinx-coroutines-test`를 추가합니다.
- **기기 테스트** — `configureInstrumentedTests()`가 `androidx.test` runner·ext-junit과 `espresso-core`를 추가합니다. espresso는 Compose `ui-test`가 끌어오는 오래된 버전이 API 36 이상 기기에서 실패해서 버전을 고정합니다. `src/androidTest`가 없는 라이브러리는 테스트 APK를 만들지 않아, `connectedAndroidTest`가 러너 없는 빈 APK를 설치하다 실패하지 않습니다.

## 모듈에서 쓰기

```kotlin
// feature/journal/impl/data/build.gradle.kts
plugins {
    alias(libs.plugins.convention.android.library)
    alias(libs.plugins.convention.hilt)
    alias(libs.plugins.convention.room)
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":feature:auth:api"))
    implementation(project(":feature:journal:api"))
    implementation(project(":feature:journal:impl:domain"))
    // ...
}
```

namespace, SDK 수준, 테스트 의존성은 플러그인이 정하므로 모듈에는 `android { }` 블록이 필요 없습니다(`:app`은 로케일 설정만 둡니다).

## 새 플러그인 추가

1. `convention/src/main/kotlin/`에 `Plugin<Project>` 구현을 추가합니다.
2. `gradle/libs.versions.toml`의 `[plugins]`에 `convention-<이름> = { id = "lifelog.<이름>", version = "unspecified" }`를 추가합니다.
3. `convention/build.gradle.kts`의 `gradlePlugin { plugins { register(...) } }`에 등록합니다. id는 카탈로그에서 읽습니다(`libs.plugins.convention.<이름>.get().pluginId`).
