/*
 * Copyright 2026 The Android Open Source Project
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
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `java-library`
    kotlin("jvm")
}

// 구조 규칙을 테스트로 쓴다.
// ktlint 는 형식을, detekt 는 금지 API 를, 여기는 "구조" 를 맡는다 —
// 레이어 의존 방향, 이름 규약처럼 설정 파일로는 적을 수 없는 것들.
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_17 }
}

dependencies {
    testImplementation(libs.konsist)
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}

// 규칙 위반도 사실일 뿐이다. 판정은 andcon 이 JUnit XML 을 읽어서 한다
tasks.withType<Test>().configureEach {
    ignoreFailures = true

    // ★ 이 테스트의 진짜 입력은 "프로젝트 전체 코드" 다.
    //   Gradle 은 konsist 모듈의 소스만 입력으로 보기 때문에, 다른 모듈을
    //   고쳐도 UP-TO-DATE 로 건너뛴다. 그러면 규칙 위반이 조용히 통과한다.
    //   실제로 그랬다 — core 에 규칙을 어기는 클래스를 넣었는데 0건이 나왔다.
    inputs.files(
        fileTree(rootDir) {
            include("**/src/**/*.kt")
            exclude("**/build/**")
        },
    ).withPropertyName("projectSources").withPathSensitivity(PathSensitivity.RELATIVE)
}
