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

/**
 * Reading speed used to estimate reading time (average English reading speed).
 */
const val WORDS_PER_MINUTE = 200

private val WHITESPACE = Regex("\\s+")

/**
 * Estimated reading time of [content] in whole minutes, rounded up so it is never 0.
 *
 * Returns null when [content] has no words, so callers show nothing rather than 0 or 1.
 */
fun readingTimeMinutes(content: String): Int? {
    val words = content.split(WHITESPACE).count { it.isNotEmpty() }
    if (words == 0) return null
    return (words + WORDS_PER_MINUTE - 1) / WORDS_PER_MINUTE
}
