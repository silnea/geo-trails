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

package com.ericafenyo.geotrails.domain


import com.ericafenyo.tracker.data.model.Result
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * Executes business logic synchronously or asynchronously using Coroutines.
 */
abstract class ParameterizedInteractor<in P, R>(
  private val coroutineDispatcher: CoroutineDispatcher
) {
  private val tag = "ParameterizedInteractor"

  /** Executes the use case asynchronously and returns a [Result].
   *
   * @return a [Result].
   *
   * @param params the input parameters to run the use case with
   */
  suspend operator fun invoke(params: P): Result<R> {
    return try {
      // Moving all use case's executions to the injected dispatcher
      // In production code, this is usually the Default dispatcher (background thread)
      // In tests, this becomes a TestCoroutineDispatcher
      withContext(coroutineDispatcher) {
        execute(params).let {
          Result.Success(it)
        }
      }
    } catch (exception: Exception) {
      Timber.e(exception)
      Result.Error(exception)
    }
  }

  /**
   * Override this to set the code to be executed.
   */
  @Throws(RuntimeException::class)
  protected abstract suspend fun execute(params: P): R
}
