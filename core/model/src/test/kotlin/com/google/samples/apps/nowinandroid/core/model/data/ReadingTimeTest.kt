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

import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class ReadingTimeTest {

    @Test
    fun thousandWords_isFiveMinutes() {
        assertEquals(5, readingTimeMinutes(words(1000)))
    }

    @Test
    fun tenWords_roundsUpToOneMinute() {
        assertEquals(1, readingTimeMinutes(words(10)))
    }

    @Test
    fun emptyContent_isNull() {
        assertNull(readingTimeMinutes(""))
    }

    @Test
    fun blankContent_isNull() {
        assertNull(readingTimeMinutes("  \n\t  \n"))
    }

    @Test
    fun exactly200Words_isOneMinute() {
        assertEquals(1, readingTimeMinutes(words(200)))
    }

    @Test
    fun words201_isTwoMinutes() {
        assertEquals(2, readingTimeMinutes(words(201)))
    }

    @Test
    fun repeatedWhitespace_isNotCountedAsWords() {
        val content = List(201) { "word" }.joinToString(separator = " \t\n  ")

        assertEquals(2, readingTimeMinutes("  $content\n\n"))
    }

    private fun words(count: Int): String = List(count) { "word" }.joinToString(" ")
}
