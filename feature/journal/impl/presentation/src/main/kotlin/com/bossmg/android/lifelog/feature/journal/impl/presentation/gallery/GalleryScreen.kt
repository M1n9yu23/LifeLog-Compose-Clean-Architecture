/*
 * Copyright 2026 MinGyu
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.bossmg.android.lifelog.feature.journal.impl.presentation.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.bossmg.android.lifelog.core.designsystem.component.LoadingContent
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme
import com.bossmg.android.lifelog.feature.journal.impl.presentation.R
import com.bossmg.android.lifelog.feature.journal.impl.presentation.component.EmptyContent

private const val COLUMNS = 3

/** Every attached photo in a grid. Messages go to the app's [snackbarHostState]. */
@Composable
internal fun GalleryRoot(
    snackbarHostState: SnackbarHostState,
    viewModel: GalleryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    state.userMessage?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message.resolve(context))
            viewModel.onAction(GalleryAction.OnMessageShown)
        }
    }

    GalleryScreen(state = state)
}

@Composable
internal fun GalleryScreen(
    state: GalleryState,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> {
            LoadingContent(modifier = modifier)
        }

        state.photoUris.isEmpty() -> {
            EmptyContent(
                title = stringResource(R.string.gallery_empty_title),
                body = stringResource(R.string.gallery_empty_body),
                modifier = modifier,
            )
        }

        else -> {
            PhotoGrid(photoUris = state.photoUris, modifier = modifier)
        }
    }
}

@Composable
private fun PhotoGrid(
    photoUris: List<String>,
    modifier: Modifier = Modifier,
) {
    val padding = LifeLogTheme.spacing.medium
    val gap = LifeLogTheme.spacing.extraSmall

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // Decode each photo at the size of its cell, not at its full resolution.
        val cellSizePx = with(LocalDensity.current) { ((maxWidth - padding * 2 - gap * (COLUMNS - 1)) / COLUMNS).roundToPx() }

        LazyVerticalGrid(
            columns = GridCells.Fixed(COLUMNS),
            contentPadding = PaddingValues(padding),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            items(photoUris, key = { it }) { uri ->
                Photo(uri = uri, sizePx = cellSizePx)
            }
        }
    }
}

@Composable
private fun Photo(
    uri: String,
    sizePx: Int,
) {
    val context = LocalContext.current
    val request =
        remember(uri, sizePx) {
            ImageRequest.Builder(context)
                .data(uri)
                .size(sizePx)
                .crossfade(true)
                .build()
        }
    val placeholderColor = MaterialTheme.colorScheme.surfaceVariant
    val placeholder = remember(placeholderColor) { ColorPainter(placeholderColor) }
    AsyncImage(
        model = request,
        contentDescription = stringResource(R.string.gallery_cd_photo),
        modifier = Modifier.aspectRatio(1f).clip(LifeLogTheme.shapes.small),
        placeholder = placeholder,
        error = placeholder,
        contentScale = ContentScale.Crop,
    )
}

@Composable
private fun GalleryScreenPreview(
    state: GalleryState,
    darkTheme: Boolean = false,
) {
    LifeLogTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            GalleryScreen(state = state)
        }
    }
}

@Preview(name = "Loading")
@Composable
private fun GalleryScreenLoadingPreview() {
    GalleryScreenPreview(state = GalleryState(isLoading = true))
}

@Preview(name = "Empty")
@Composable
private fun GalleryScreenEmptyPreview() {
    GalleryScreenPreview(state = GalleryState(isLoading = false))
}

@Preview(name = "Empty, dark")
@Composable
private fun GalleryScreenEmptyDarkPreview() {
    GalleryScreenPreview(state = GalleryState(isLoading = false), darkTheme = true)
}

@Preview(name = "Photos")
@Composable
private fun GalleryScreenPhotosPreview() {
    GalleryScreenPreview(state = GalleryState(isLoading = false, photoUris = List(10) { "content://photo/$it" }))
}

@Preview(name = "Photos, dark")
@Composable
private fun GalleryScreenPhotosDarkPreview() {
    GalleryScreenPreview(
        state = GalleryState(isLoading = false, photoUris = List(10) { "content://photo/$it" }),
        darkTheme = true,
    )
}
