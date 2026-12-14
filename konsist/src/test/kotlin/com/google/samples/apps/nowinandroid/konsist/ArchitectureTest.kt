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
package com.google.samples.apps.nowinandroid.konsist

import com.lemonappdev.konsist.api.Konsist
import kotlin.test.assertTrue
import org.junit.Test

/**
 * 구조 규칙.
 *
 * ktlint 는 형식을, detekt 는 금지 API 를 본다. 둘 다 설정 파일로 적을 수 있다.
 * 레이어 의존 방향이나 "이 접미사면 이 모양이어야 한다" 같은 건 설정으로 못 적는다.
 * 그래서 테스트로 쓴다.
 *
 * 규칙은 지어내지 않았다. 지금 코드에서 뽑았고, 전부 100% 성립한다.
 *   core -> feature import  0건
 *   *UseCase 의 operator invoke  3/3
 *   ViewModel 의 위치  7/7
 * 어기는 곳이 생기면 그때부터 잡힌다.
 *
 * 실패해도 빌드를 죽이지 않는다 (ignoreFailures). JUnit XML 을 andcon 이 읽는다.
 */
class ArchitectureTest {
    private val project = Konsist.scopeFromProject()

    /** 위반 목록을 한 줄씩 들여써서 붙인다. 실패 메시지에 그대로 들어간다. */
    private fun lines(violations: List<String>): String =
        violations.joinToString(separator = "") { "\n  $it" }

    @Test
    fun `core 모듈은 feature 를 import 하지 않는다`() {
        val violations =
            project.files
                .filter { "/core/" in it.path }
                .filter { file ->
                    file.imports.any {
                        it.name.startsWith("com.google.samples.apps.nowinandroid.feature")
                    }
                }
                .map { it.path }

        val message = "core 가 feature 를 import 했다. 의존은 feature -> core 한 방향이다:"
        assertTrue(violations.isEmpty(), message + lines(violations))
    }

    @Test
    fun `UseCase 는 operator fun invoke 를 갖는다`() {
        val violations =
            project.classes()
                .filter { it.name.endsWith("UseCase") }
                .filter { klass ->
                    klass.functions().none { it.name == "invoke" && it.hasOperatorModifier }
                }
                .map { it.name }

        val message = "UseCase 는 함수처럼 불린다. operator fun invoke 를 둬라:"
        assertTrue(violations.isEmpty(), message + lines(violations))
    }

    @Test
    fun `ViewModel 은 app 이나 feature 에만 둔다`() {
        val violations =
            project.classes()
                .filter { it.name.endsWith("ViewModel") }
                .filterNot { "/app/" in it.path || "/feature/" in it.path }
                .map { "${it.name}  (${it.path})" }

        val message = "ViewModel 은 화면에 붙는 것이다. core 에 두면 재사용이 아니라 결합이 된다:"
        assertTrue(violations.isEmpty(), message + lines(violations))
    }
}
