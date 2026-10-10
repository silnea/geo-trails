/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2021 Eric Afenyo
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

import com.ericafenyo.geotrails.infrastructure.trail.local.TrailEntity
import java.time.Instant

object TestDatabaseUtils {
  fun createAdventure(adventureId: String) = TrailEntity(
    id = adventureId,
    title = "Adventure title",
    speed = 20.0,
    duration = 2000,
    distance = 200.0,
    calories = 1200,
    startTime = Instant.parse("2022-07-22T18:30:19.314021Z"),
    endTime = Instant.parse("2022-07-23T00:30:19.341963Z"),
    imagePath = "https://images.example.com/01392b74d79b482f891be0dc71e37acb.png"
  )
}
