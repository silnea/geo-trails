/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2022 Eric Afenyo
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

package com.ericafenyo.tracker

import com.ericafenyo.tracker.analysis.Analyser
import com.ericafenyo.tracker.database.Cache
import com.ericafenyo.tracker.database.analyzed.AnalyzedData
import com.ericafenyo.tracker.database.analyzed.AnalyzedDataCache
import com.ericafenyo.tracker.database.record.Record
import com.ericafenyo.tracker.database.record.RecordCache
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val trackerModule = module {
  single { TrackerStateStore(androidContext()) }
  single { Tracker(androidContext()) }
  // M-9: RecordCache registered as Koin single — replaces hand-rolled getInstance() singleton
  single<Cache<Record>> { RecordCache(androidContext()) }
  // M-9: AnalyzedDataCache registered as Koin single — replaces hand-rolled getInstance() singleton
  single<Cache<AnalyzedData>> { AnalyzedDataCache(androidContext()) }
  // M-9: Analyser injected with Cache<Record> and Cache<AnalyzedData> — no more getInstance() calls
  single { Analyser(androidContext(), get(), get()) }
}
