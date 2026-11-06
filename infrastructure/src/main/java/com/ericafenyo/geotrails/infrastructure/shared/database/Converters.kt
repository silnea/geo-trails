/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2021 TransWay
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

package com.ericafenyo.geotrails.infrastructure.shared.database

import androidx.room.TypeConverter
import com.ericafenyo.geotrails.infrastructure.settings.local.QuestsRecord
import com.ericafenyo.geotrails.infrastructure.shared.serialization.KotlinJsonSerializer
import java.time.Instant
import org.json.JSONArray

class InstantConverter {
  @TypeConverter
  fun toInstant(milliseconds: Long): Instant = Instant.ofEpochMilli(milliseconds)

  @TypeConverter
  fun toLong(instant: Instant): Long = instant.toEpochMilli()
}

object Converters {
  private val serializer = KotlinJsonSerializer.getInstance()

  @TypeConverter
  fun fromStrings(points: String): List<String> {
    return listOf()
  }

  @TypeConverter
  fun toStrings(points: List<String>): String {
    return JSONArray().toString()
  }

  @TypeConverter
  fun fromQuests(quests: String): QuestsRecord {
    return serializer.fromJson(quests, QuestsRecord.serializer())
  }

  @TypeConverter
  fun toQuests(quests: QuestsRecord): String {
    return serializer.toJson(quests, QuestsRecord.serializer())
  }
}

class CoordinateConverter {
  @TypeConverter
  fun fromCoordinate(coordinate: CoordinateRecord): String {
    return KotlinJsonSerializer.getInstance().toJson(coordinate, CoordinateRecord.serializer())
  }

  @TypeConverter
  fun toCoordinate(json: String): CoordinateRecord {
    return KotlinJsonSerializer.getInstance().fromJson(json, CoordinateRecord.serializer())
  }
}
