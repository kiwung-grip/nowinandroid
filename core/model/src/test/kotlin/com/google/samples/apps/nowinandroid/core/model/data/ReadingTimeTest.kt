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

package com.google.samples.apps.nowinandroid.core.model.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReadingTimeTest {
    private fun words(count: Int) = List(count) { "word" }.joinToString(" ")

    @Test
    fun thousandWords_isFiveMinutes() = assertEquals(5, readingTimeMinutes(words(1000)))

    @Test
    fun tenWords_roundsUpToOneMinute() = assertEquals(1, readingTimeMinutes(words(10)))

    @Test
    fun exactlyOneMinuteOfWords_isOneMinute() = assertEquals(1, readingTimeMinutes(words(200)))

    @Test
    fun oneWordOverAMinute_roundsUpToTwoMinutes() = assertEquals(2, readingTimeMinutes(words(201)))

    @Test
    fun emptyContent_isNull() = assertNull(readingTimeMinutes(""))

    @Test
    fun blankContent_isNull() = assertNull(readingTimeMinutes("  \n\t "))

    @Test
    fun newlinesAndRepeatedSpaces_countAsSingleSeparators() =
        assertEquals(1, readingTimeMinutes("  one\n\ntwo   three\tfour  "))

    @Test
    fun repeatedSeparators_doNotInflateCount() =
        assertEquals(2, readingTimeMinutes(words(201).replace(" ", " \n  ")))
}
