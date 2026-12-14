/*
 * Copyright 2021 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.samples.apps.nowinandroid

import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.withType

/**
 * `-PaxNoScreenshot` 이 붙으면 화면 테스트를 건너뛴다.
 *
 * 스크린샷 테스트는 별개 러너가 아니라 보통 JUnit 테스트다 —
 * `ForYouScreenScreenshotTests` 가 `ForYouViewModelTest` 와 같은
 * `testDemoDebugUnitTest` 결과 XML 에 들어 있다. 그래서 로직 테스트를 돌리면
 * 화면 테스트도 같이 돈다.
 *
 * 이미지가 두 번 **쓰이는** 건 아니다. Roborazzi 는 record/compare/verify
 * 플래그가 없으면 캡처를 건너뛴다 (출력 폴더를 지우고 돌려서 확인: PNG 0장).
 * 겹치는 것은 파일이 아니라 **Compose 렌더와 Robolectric 구동**이고, 그게 비싸다.
 *
 * 실측 (feature/foryou/impl, `--rerun` 으로 테스트 태스크만)
 * ```
 * 화면 포함  16.19초
 * 화면 제외   2.75초
 * ```
 *
 * 가르는 이유는 속도가 아니라 **실패 원인**이다.
 * - 로직 테스트가 빨개지면 로직이 틀린 것
 * - 화면 비교가 빨개지면 화면이 달라진 것 (고장일 수도, 의도일 수도)
 *
 * 한 태스크가 둘 다 보면 이 구분이 사라진다.
 *
 * 속성을 안 주면 아무것도 안 바뀐다 — CI 와 사람의 평소 실행은 그대로다.
 */
internal fun Project.configureAxScreenshotFilter() {
    if (!providers.gradleProperty("axNoScreenshot").isPresent) return
    tasks.withType<Test>().configureEach {
        filter {
            excludeTestsMatching("*ScreenshotTests")
            // 화면 테스트밖에 없는 모듈에서 "테스트가 없다"로 죽지 않게
            isFailOnNoMatchingTests = false
        }
    }
}
