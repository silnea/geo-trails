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

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ericafenyo.geotrails.infrastructure.trail.local.TrailDao
import com.google.common.truth.Truth.assertThat
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(manifest = Config.NONE)
@OptIn(ExperimentalCoroutinesApi::class)
class TrailTest : DatabaseTest() {
  private lateinit var trailDao: TrailDao

  private val adventureId = "611947c1cd3f6222c84c4966"
  private val adventureUuid = "ac42f8ee-c3a3-4a1d-b88d-57b643483898"
  private val adventure = TestDatabaseUtils.createAdventure(adventureId)

  @Before
  fun setup() {
    trailDao = database.getTrailDao()
  }

  @Test
  fun insert() {
    runTest {
      // Given that we insert an adventure
      trailDao.insert(adventure)

      // When we access the inserted Adventure
      val savedAdventure = trailDao.getTrail(adventureId)

      // Then it must match the local variable 'adventureId'.
      assertThat(savedAdventure.id).isEqualTo(adventureId)
    }
  }

  @Test
  fun `insert with the same adventureId`() {
    runTest {
      // Given we insert an Adventure
      trailDao.insert(adventure)

      // When we insert another Adventure copy with the same Id
      val newTitle = "Adventure title 2"
      trailDao.insert(adventure.copy(title = newTitle))

      // Then we should not have the update
      assertThat(trailDao.getTrail(adventureId).title)
        .isNotEqualTo(newTitle)
    }
  }

  @Test
  fun `delete adventure by id`() {
    runTest {
      // Given we insert two Adventures
      trailDao.insert(adventure)
      val secondAdventure = TestDatabaseUtils.createAdventure(UUID.randomUUID().toString()).copy(
        id = adventureUuid
      )
      trailDao.insert(secondAdventure)

      // Then the database should contain 2 Adventures
      assertThat(trailDao.getTrails().size).isEqualTo(2)

      // When we delete one of the adventures
      trailDao.deleteById(adventureUuid)

      // Then we should have only one adventure left
      assertThat(trailDao.getTrails().size).isEqualTo(1)
    }
  }

  @Test
  fun `delete all adventures`() {
    runTest {
      // Given we insert two Adventures
      trailDao.insert(adventure)
      trailDao.insert(
        adventure.copy(
          id = "258cb9c2-9752-4002-8ec0-d31dacc739d2"
        )
      )

      // Then the database should contain 2 Adventures
      assertThat(trailDao.getTrails().size).isEqualTo(2)

      // When we delete all the adventures
      trailDao.deleteAll()

      // Then the database should be empty
      assertThat(trailDao.getTrails().size).isEqualTo(0)
    }
  }
}
