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

package com.ericafenyo.geotrails.presentation.trail.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import coil.compose.AsyncImage
import com.ericafenyo.geotrails.presentation.shared.ui.icons.Icons
import com.ericafenyo.geotrails.presentation.shared.ui.theme.AppTheme
import com.ericafenyo.geotrails.presentation.trail.details.TrailDetailsUiState.Loading
import com.ericafenyo.geotrails.presentation.trail.details.TrailDetailsUiState.Success
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import java.time.Duration
import timber.log.Timber

@Composable
fun TrailDetailsContent(
  onBackPressed: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: TrailDetailsViewModel = koinViewModel()
) {
  AppTheme {
    TrailDetails(onBackPressed, modifier, viewModel)
  }
}


@Composable
fun TrailDetails(
  onBackPressed: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: TrailDetailsViewModel
) {
  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = { Text(text = "Details") },
        navigationIcon = {
          IconButton(onClick = onBackPressed) {
            Icon(painter = Icons.ArrowLeft, contentDescription = null)
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface
        )
      )
    }
  ) { padding ->
    val state by viewModel.state.collectAsState()

    Timber.tag("DEBUGGING_LOG").i("$padding")

    when (state) {
      is Loading -> {
        Text(text = "Loading...")
      }

      is Success -> {
        val trail = (state as Success).trail
        // TODO: stub until trail stats and images have a source. Trail is metadata-only.
        val imageUrl = ""
        val distance = 0
        val altitude = 0
        val duration = 0L
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(color = MaterialTheme.colorScheme.surface)
        ) {
          Column {
            ImageCarousel(imageUrl = imageUrl)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
              text = trail.title,
              style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row {
              Text(text = "${distance}m - ")
              Text(text = "${altitude}m - ")
              Text(text = Duration.ofSeconds(duration).toString())
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = trail.description)
          }
        }
      }
    }
  }
}

@Composable
fun ImageCarousel(
  modifier: Modifier = Modifier,
  imageUrl: String,
) {
  Box(modifier = modifier) {
    val pageState = rememberPagerState(pageCount = { 10 })

    HorizontalPager(state = pageState) {
      AsyncImage(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(1F),
        model = "https://d2ucnymlzowcof.cloudfront.net/${imageUrl}",
        contentDescription = null,
        contentScale = ContentScale.Crop
      )
    }

    Row(
      modifier = Modifier
        .padding(8.dp)
        .clip(RoundedCornerShape(4.dp))
        .background(Color(0xFF2B2B2B))
        .padding(6.dp)
        .align(Alignment.BottomEnd),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        modifier = Modifier.size(16.dp),
        painter = Icons.Camera,
        tint = Color.White,
        contentDescription = null,
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = "${pageState.currentPage + 1}/${pageState.pageCount}",
        color = Color.White
      )
    }
  }
}


@Preview
@Composable
fun PreviewCarousel() {
  ImageCarousel(
    modifier = Modifier
      .fillMaxWidth()
      .background(Color.White),
    imageUrl = ""
  )
}