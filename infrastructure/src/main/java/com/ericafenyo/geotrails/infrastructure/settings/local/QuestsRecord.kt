/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2023 Eric Afenyo
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.ericafenyo.geotrails.infrastructure.settings.local

import com.ericafenyo.geotrails.domain.model.CaloriesQuest
import com.ericafenyo.geotrails.domain.model.DistanceQuest
import com.ericafenyo.geotrails.domain.model.Quests
import kotlinx.serialization.Serializable

/**
 * The `quests` column of the settings table, stored as JSON. The field names are the stored keys,
 * so they must not change without a database migration.
 */
@Serializable
data class QuestsRecord(
  val calories: TargetRecord<Int>,
  val distance: TargetRecord<Double>,
)

@Serializable
data class TargetRecord<T>(val target: T)

fun QuestsRecord.toModel() = Quests(
  calories = CaloriesQuest(target = calories.target),
  distance = DistanceQuest(target = distance.target),
)

fun Quests.toRecord() = QuestsRecord(
  calories = TargetRecord(calories.target),
  distance = TargetRecord(distance.target),
)
