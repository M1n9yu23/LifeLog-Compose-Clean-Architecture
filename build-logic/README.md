# build-logic

모듈 빌드 설정을 모아 둔 Gradle 컨벤션 플러그인 included build입니다. 루트 `settings.gradle.kts`가 `pluginManagement { includeBuild("build-logic") }`로 포함하고, 각 모듈의 `build.gradle.kts`에는 플러그인 alias와 그 모듈만의 의존성만 남깁니다.

```text
build-logic/
├── settings.gradle.kts         루트의 gradle/libs.versions.toml을 "libs" 카탈로그로 연결
└── convention/
    ├── build.gradle.kts        플러그인 등록
    └── src/main/kotlin/
        ├── *ConventionPlugin.kt
        └── com/bossmg/android/lifelog/convention/
            ├── ProjectExtensions.kt   libs, ROOT_PACKAGE, catalogVersion(), pathToPackageName()
            ├── KotlinJvm.kt           configureKotlin()
            ├── UnitTests.kt           configureUnitTests()
            └── InstrumentedTests.kt   configureInstrumentedTests()
```

AGP, Kotlin, Compose, KSP, Room Gradle 플러그인은 `compileOnly`로만 의존하고, 실제 버전은 루트 `build.gradle.kts`의 `apply false` 선언이 정합니다. `validatePlugins`는 경고도 실패로 처리합니다.

## 플러그인

id는 `lifelog.<이름>`, 카탈로그 alias는 `convention-<이름>`이고, 모듈에서는 `alias(libs.plugins.convention.<이름>)`으로 적용합니다.

- `jvm.library`: `kotlin.jvm`과 serialization 플러그인, `kotlinx-coroutines-core`. `core:domain`, 각 기능의 `api`와 `impl:domain`에 씁니다.
- `android.library`: `com.android.library`와 serialization 플러그인, 모듈 경로로 만든 namespace, 카탈로그의 compileSdk·minSdk, `kotlinx-coroutines-core`. `core:camera`와 각 기능의 `impl:data`에 씁니다.
- `android.library.compose`: `android.library`에 Compose 컴파일러 플러그인과 Compose BOM, `ui`, `material3`, `ui-tooling-preview`(debug에는 `ui-tooling`)를 더합니다. `core:presentation`, `core:designsystem`에 씁니다.
- `android.feature`: `android.library.compose`와 `hilt`에 `core:presentation`, `core:designsystem`, lifecycle·Hilt ViewModel Compose 의존성을 더하고 `navigation-compose`를 `api`로 노출합니다. 각 기능의 `impl:presentation`에 씁니다.
- `android.application`: `com.android.application`과 serialization 플러그인, applicationId와 SDK 수준·버전 코드/이름(카탈로그), `buildConfig`, release의 R8 코드·리소스 축소. 직접 적용하지 않고 `android.application.compose`가 적용합니다.
- `android.application.compose`: `android.application`에 Compose 컴파일러 플러그인과 Compose BOM, `activity-compose`, `ui`, `material3`(debug에는 `ui-tooling`, `ui-test-manifest`)를 더합니다. `:app`에 씁니다.
- `hilt`: KSP와 `hilt-compiler`. JVM 모듈에는 `hilt-core`를, Android 모듈에는 Hilt Gradle 플러그인과 `hilt-android`를 추가합니다. `@Inject` 클래스나 Hilt 모듈이 있는 모듈에 씁니다.
- `room`: Room Gradle 플러그인과 KSP, `room-runtime`, `room-compiler`. 스키마는 `$projectDir/schemas`에 생기고 커밋합니다. 엔티티를 가진 `feature:journal:impl:data`에만 씁니다.

`android.feature`가 `navigation-compose`를 `api`로 노출하는 이유는 Navigation 2에서 기능이 `NavGraphBuilder` 확장 함수로 화면을 등록하고, 그 시그니처에 `navigation-compose` 타입이 나오기 때문입니다.

## 공용 설정

아래 설정은 기본 플러그인인 `jvm.library`, `android.library`, `android.application`이 적용합니다. Compose 플러그인과 `android.feature`는 이 플러그인을 먼저 적용하므로 같은 설정을 받습니다.

- SDK 수준, applicationId, 버전 코드/이름은 `gradle/libs.versions.toml`의 `[versions]`(`projectCompileSdkVersion`, `projectMinSdkVersion` 등)에서 `catalogVersion()`, `catalogVersionInt()`로 읽습니다. 모듈에서는 SDK 수준을 적지 않습니다.
- namespace는 `pathToPackageName()`이 모듈 경로로 만듭니다. `:feature:journal:impl:data`는 `com.bossmg.android.lifelog.feature.journal.impl.data`가 됩니다.
- Java/Kotlin 타깃은 17입니다. `configureKotlin()`은 Kotlin 모듈 이름도 경로로 만듭니다(`feature-journal-impl-data`). `api`, `data`처럼 이름이 같은 모듈이 여럿이라 기본 이름을 쓰면 앱을 패키징할 때 `META-INF/<name>.kotlin_module`이 충돌하기 때문입니다.
- `configureUnitTests()`는 JUnit Platform을 켜고 JUnit BOM, `junit-jupiter`, `junit-platform-launcher`, AssertK, Turbine, `kotlinx-coroutines-test`를 추가합니다.
- Android 플러그인은 `configureInstrumentedTests()`로 `androidx.test` runner, ext-junit, `espresso-core`도 추가합니다. Compose `ui-test`가 끌어오는 오래된 espresso는 API 36 이상 기기에서 실패해서 버전을 고정했습니다. `src/androidTest`가 없는 라이브러리는 테스트 APK를 만들지 않아서, `connectedAndroidTest`가 러너 없는 빈 APK를 설치하다 실패하지 않습니다.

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

namespace, SDK 수준, 테스트 의존성은 플러그인이 정하므로 모듈에 `android { }` 블록이 없어도 됩니다. `:app`에만 로케일 설정이 있습니다.

## 새 플러그인 추가

1. `convention/src/main/kotlin/`에 `Plugin<Project>` 구현을 추가합니다.
2. `gradle/libs.versions.toml`의 `[plugins]`에 `convention-<이름> = { id = "lifelog.<이름>", version = "unspecified" }`를 추가합니다.
3. `convention/build.gradle.kts`의 `gradlePlugin { plugins { register(...) } }`에 등록합니다. id는 카탈로그에서 읽습니다(`libs.plugins.convention.<이름>.get().pluginId`).
