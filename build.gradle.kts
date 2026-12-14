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

/*
 * By listing all the plugins used throughout all subprojects in the root project build script, it
 * ensures that the build script classpath remains the same for all projects. This avoids potential
 * problems with mismatching versions of transitive plugin dependencies. A subproject that applies
 * an unlisted plugin will have that plugin and its dependencies _appended_ to the classpath, not
 * replacing pre-existing dependencies.
 */
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.baselineprofile) apply false
    alias(libs.plugins.compose) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.dependencyGuard) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.firebase.perf) apply false
    alias(libs.plugins.gms) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.google.osslicenses) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.spotless) apply false
    alias(libs.plugins.detekt)
    alias(libs.plugins.nowinandroid.root)
}

// detekt - 금지 API 를 비롯한 코틀린 정적 분석.
// 루트에서 한 번만 돌려 전 모듈의 .kt 를 훑는다 (모듈마다 플러그인을 붙이지 않는다).
detekt {
    buildUponDefaultConfig = true
    ignoreFailures = true // 사실만 낸다. 판정은 andcon 이
    parallel = true
    config.setFrom(files("config/detekt/detekt.yml"))
    source.setFrom(files(rootDir))
}

tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    exclude("**/build/**", "**/resources/**", "**/.gradle/**")
    reports {
        xml.required.set(true)
        html.required.set(false)
        txt.required.set(false)
        sarif.required.set(false)
        md.required.set(false)
    }
}

// ── ktlint — 변경분만 검사하고 JSON 리포트를 낸다 ──────────────────────
// 예전에는 ktlint.sh 가 brew 로 깐 바이너리를 불렀다. 그러면 기계마다 버전이
// 달라서 같은 코드가 다른 판정을 받는다. Gradle 이 받아오면 버전이 고정된다.
//
// ★ 빌드를 실패시키지 않는다. 사실(리포트)만 내고 판정은 andcon 이 한다 —
//   여기서 막으면 띄어쓰기 하나로 전체가 멈춘다.

// ktlint-cli 는 변이가 둘이다. shadowed 가 의존성을 전부 품은 단일 jar 다
val ktlintCli: Configuration by configurations.creating {
    attributes {
        attribute(
            Bundling.BUNDLING_ATTRIBUTE,
            objects.named(Bundling::class.java, Bundling.SHADOWED),
        )
    }
}

dependencies {
    ktlintCli("com.pinterest.ktlint:ktlint-cli:${libs.versions.ktlint.get()}")
}

// 기준 브랜치와의 차이. 한 티켓이 바꾼 것 "전부" 가 검사 범위여야 하므로
// 마지막 커밋(HEAD^)이 아니라 분기점부터 본다.  -PaxBase=develop 으로 바꾼다
val axBase = (findProperty("axBase") as String?) ?: "main"
val axKtlintOut =
    (findProperty("axKtlintOut") as String?)
        ?: layout.buildDirectory.file("reports/ktlint/ktlint.json").get().asFile.path

// git 은 providers.exec 로 돌린다. 설정 캐시가 이걸 입력으로 추적해 준다 —
// doFirst 안에서 직접 돌리면 스크립트 객체를 붙잡아 캐시가 깨진다
val axChangedKt: Provider<List<String>> =
    providers.exec { commandLine("git", "merge-base", axBase, "HEAD") }
        .standardOutput.asText
        .map { it.trim() }
        .flatMap { base ->
            providers.exec { commandLine("git", "diff", "--name-only", "--diff-filter=d", base) }
                .standardOutput.asText
        }
        .map { out ->
            out.lines().map(String::trim)
                .filter { it.endsWith(".kt") || it.endsWith(".kts") }
        }

tasks.register<JavaExec>("ktlintChanged") {
    group = "verification"
    description = "기준 브랜치와 달라진 코틀린 파일만 ktlint 로 검사한다 (JSON 리포트)"
    classpath = ktlintCli
    mainClass.set("com.pinterest.ktlint.Main")
    isIgnoreExitValue = true

    val changed = axChangedKt
    val outPath = axKtlintOut
    val baseRef = axBase

    doFirst {
        val files = changed.get()
        val out = File(outPath)
        out.parentFile?.mkdirs()
        if (files.isEmpty()) {
            out.writeText("[]")
            logger.lifecycle("ktlint - 변경된 코틀린 파일 없음 -> $outPath")
            throw StopExecutionException()
        }
        logger.lifecycle("ktlint - ${files.size}개 파일 검사 (기준 $baseRef) -> $outPath")
        (this as JavaExec).args = files + listOf("--relative", "--reporter=json,output=$outPath")
    }
}

// ── detekt — 변경분만 ───────────────────────────────────────────────────
// 전체(detekt)와 변경분(detektChanged)을 둘 다 둔다.
// 한 점수 안에 "전체를 본 도구"와 "변경분만 본 도구"가 섞이면 안 된다 —
// 남의 코드 때문에 내 점수가 깎인다.
// 설정 단계에서 미리 풀어 둔다.
// Provider 를 람다로 변환해 태스크에 넣으면 그 람다가 스크립트 자신(this$0)을
// 붙잡아 설정 캐시가 깨진다. providers.exec 는 설정 캐시가 입력으로 추적하므로
// 여기서 .get() 해도 매번 git 이 돌지는 않는다.
val axChangedFiles: List<File> =
    axChangedKt.get().map { File(rootDir, it) }.filter { it.exists() }

val axDetektOut =
    (findProperty("axDetektOut") as String?)
        ?: layout.buildDirectory.file("reports/detekt/detekt-changed.xml").get().asFile.path

tasks.register<io.gitlab.arturbosch.detekt.Detekt>("detektChanged") {
    group = "verification"
    description = "기준 브랜치와 달라진 코틀린 파일만 detekt 로 검사한다"
    buildUponDefaultConfig = true
    ignoreFailures = true
    config.setFrom(files("config/detekt/detekt.yml"))
    setSource(files(axChangedFiles))
    reports {
        xml.required.set(true)
        xml.outputLocation.set(File(axDetektOut))
        html.required.set(false)
        txt.required.set(false)
        sarif.required.set(false)
        md.required.set(false)
    }
    val outPath = axDetektOut
    val nChanged = axChangedFiles.size
    doFirst {
        if (nChanged == 0) {
            val f = File(outPath)
            f.parentFile?.mkdirs()
            f.writeText(
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
                    "<checkstyle version=\"4.3\"></checkstyle>\n",
            )
            logger.lifecycle("detekt - 변경된 코틀린 파일 없음 -> $outPath")
            throw StopExecutionException()
        }
        logger.lifecycle("detekt - ${nChanged}개 파일 검사 -> $outPath")
    }
}
