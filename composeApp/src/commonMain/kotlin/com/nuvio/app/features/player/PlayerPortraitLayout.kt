package com.nuvio.app.features.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.details.MetaDetailsRepository
import com.nuvio.app.features.details.MetaPerson
import com.nuvio.app.features.details.MetaScreenSettingsRepository
import com.nuvio.app.features.details.MetaVideo
import com.nuvio.app.features.details.seasonLabel
import com.nuvio.app.features.watched.WatchedRepository
import com.nuvio.app.features.watching.application.WatchingState
import com.nuvio.app.features.watchprogress.WatchProgressRepository
import com.nuvio.app.features.watchprogress.buildPlaybackVideoId
import org.jetbrains.compose.resources.stringResource

// ---------------------------------------------------------------------------------------------
// Portrait player: controls drawn on top of the 16:9 video
// ---------------------------------------------------------------------------------------------

@Composable
internal fun PlayerScreenRuntime.RenderPortraitControls(
    qualityLabel: String,
    onQualityClick: (() -> Unit)?,
    onMinimizeClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val snapshot = playbackSnapshot
    val displayedPositionMs = scrubbingPositionMs ?: snapshot.positionMs
    val orientationToggleSupported = rememberPlayerOrientationToggleSupported()
    var menuOpen by remember { mutableStateOf(false) }
    val white = Color.White

    // Hide the controls by themselves a few seconds after the last touch while playing.
    LaunchedEffect(
        controlsActivityTick,
        snapshot.isPlaying,
        isScrubbingTimeline,
        isTouchingTimeline,
        menuOpen,
    ) {
        if (!snapshot.isPlaying || isScrubbingTimeline || isTouchingTimeline || menuOpen) {
            return@LaunchedEffect
        }
        delay(3500)
        controlsVisible = false
    }

    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.40f))
            // A tap on the empty part of the video hides the controls.
            .pointerInput(Unit) {
                detectTapGestures(onTap = { controlsVisible = false })
            },
    ) {
        // Top bar: back (minimize), quality, more
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    // Shrink into the in-app mini player when possible, so the user can keep
                    // browsing. If that is not available, close the player.
                    if (onMinimizeClick != null) onMinimizeClick() else exitPlayer()
                },
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Minimize",
                    tint = white,
                    modifier = Modifier.size(30.dp),
                )
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    text = qualityLabel,
                    color = white,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (onQualityClick != null) {
                                Modifier.clickable {
                                    controlsActivityTick += 1
                                    onQualityClick()
                                }
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
            Box {
                IconButton(
                    onClick = {
                        menuOpen = true
                        controlsActivityTick += 1
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More",
                        tint = white,
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Resize: " + stringResource(resizeMode.labelRes)) },
                        onClick = {
                            menuOpen = false
                            cycleResizeMode()
                            controlsActivityTick += 1
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Playback info") },
                        onClick = {
                            menuOpen = false
                            openStreamInfo()
                        },
                    )
                    if (onMinimizeClick != null) {
                        DropdownMenuItem(
                            text = { Text("Minimize") },
                            onClick = {
                                menuOpen = false
                                onMinimizeClick()
                            },
                        )
                    }
                }
            }
        }

        // Centre: back 10, play/pause, forward 10
        Row(
            modifier = Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(34.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PortraitSkipButton(
                seconds = playerSettingsUiState.skipBackwardSeconds,
                forward = false,
                onClick = {
                    controlsActivityTick += 1
                    seekBy(-skipStepMs(PlayerSeekDirection.Backward))
                },
            )
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .background(white)
                    .clickable {
                        controlsActivityTick += 1
                        togglePlayback()
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (snapshot.isLoading && !snapshot.isPlaying) {
                    CircularProgressIndicator(
                        color = Color.Black,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(30.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
            PortraitSkipButton(
                seconds = playerSettingsUiState.skipForwardSeconds,
                forward = true,
                onClick = {
                    controlsActivityTick += 1
                    seekBy(skipStepMs(PlayerSeekDirection.Forward))
                },
            )
        }

        // Bottom: seek bar, time, fullscreen
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp),
        ) {
            PlayerTimeline(
                snapshot = snapshot,
                displayedPositionMs = displayedPositionMs,
                onScrubChange = { positionMs ->
                    isScrubbingTimeline = true
                    scrubbingPositionMs = positionMs
                    controlsActivityTick += 1
                },
                onScrubFinished = { positionMs ->
                    val targetMs = if (isPartyControlLocked) ownSeekTarget(positionMs) else positionMs
                    if (targetMs == null) {
                        isScrubbingTimeline = false
                        scrubbingPositionMs = null
                    } else {
                        finishTimelineScrub(targetMs)
                        playerController?.seekTo(targetMs)
                        scheduleProgressSyncAfterSeek()
                        publishPartyPlayback(positionMs = targetMs)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                onTouchChange = { touching -> isTouchingTimeline = touching },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatPlaybackTime(displayedPositionMs) + " / " +
                        formatPlaybackTime(snapshot.durationMs),
                    color = white,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (orientationToggleSupported) {
                    IconButton(
                        onClick = {
                            controlsActivityTick += 1
                            PlayerOrientationPreference.toggle()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Fullscreen",
                            tint = white,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PortraitSkipButton(
    seconds: Int,
    forward: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Replay,
            contentDescription = if (forward) "Skip forward" else "Skip back",
            tint = Color.White,
            modifier = Modifier
                .size(30.dp)
                .graphicsLayer(scaleX = if (forward) -1f else 1f),
        )
        Text(
            text = seconds.toString(),
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Portrait player: information (movies) or episodes (series) shown under the video
// ---------------------------------------------------------------------------------------------

@Composable
internal fun PlayerScreenRuntime.PortraitInfoPanel(modifier: Modifier = Modifier) {
    val runtime = this
    val tokens = MaterialTheme.nuvio

    val metaState by MetaDetailsRepository.uiState.collectAsStateWithLifecycle()
    val watchProgressState by WatchProgressRepository.uiState.collectAsStateWithLifecycle()
    val watchedState by WatchedRepository.uiState.collectAsStateWithLifecycle()
    val metaScreenSettings by MetaScreenSettingsRepository.uiState.collectAsStateWithLifecycle()

    var fetchedMeta by remember(parentMetaId) { mutableStateOf<MetaDetails?>(null) }
    val meta: MetaDetails? = metaState.meta?.takeIf { it.id == parentMetaId }
        ?: MetaDetailsRepository.peek(parentMetaType, parentMetaId)
        ?: fetchedMeta

    LaunchedEffect(parentMetaId, parentMetaType) {
        if (meta == null && !isLiveTvPlayback) {
            fetchedMeta = runCatching {
                MetaDetailsRepository.fetch(parentMetaType, parentMetaId)
            }.getOrNull()
        }
    }
    LaunchedEffect(meta) {
        val videos = meta?.videos.orEmpty()
        if (playerMetaVideos.isEmpty() && videos.isNotEmpty()) {
            playerMetaVideos = videos
        }
    }

    val castAvailable by remember(runtime) {
        derivedStateOf {
            runtime.playbackSnapshot.castAvailable || runtime.playbackSnapshot.castDeviceName != null
        }
    }
    val share = rememberPlayerShareAction()

    var descriptionExpanded by remember(parentMetaId) { mutableStateOf(false) }
    var audioMenuOpen by remember { mutableStateOf(false) }

    // Episodes (series only)
    val episodes = playerMetaVideos
    val groupedEpisodes = remember(episodes) {
        episodes
            .filter { it.season != null || it.episode != null }
            .groupBy { it.season?.coerceAtLeast(0) ?: 0 }
    }
    val seasons = remember(groupedEpisodes) {
        groupedEpisodes.keys.filter { it > 0 }.sorted() + groupedEpisodes.keys.filter { it == 0 }
    }
    val currentSeason = activeSeasonNumber
    val currentEpisode = activeEpisodeNumber
    var selectedSeason by remember(currentSeason, seasons) {
        mutableIntStateOf(
            when {
                currentSeason != null && currentSeason in seasons -> currentSeason
                seasons.isNotEmpty() -> seasons.first()
                else -> 1
            },
        )
    }
    val seasonEpisodes = remember(groupedEpisodes, selectedSeason) {
        (groupedEpisodes[selectedSeason] ?: emptyList()).sortedBy { it.episode ?: 0 }
    }
    val progressByVideoId = remember(watchProgressState, parentMetaId) {
        watchProgressState.byVideoIdForContent(parentMetaId)
    }

    val onEpisodeClick: (MetaVideo) -> Unit = { episode ->
        controlsActivityTick += 1
        val handled = selectDownloadedEpisodeForPlayback(
            parentMetaId = parentMetaId,
            episode = episode,
            onDownloadedEpisodeSelected = { item, video -> switchToDownloadedEpisode(item, video) },
        )
        if (!handled) {
            PlayerStreamsRepository.loadEpisodeStreams(
                type = contentType ?: parentMetaType,
                parentMetaId = parentMetaId,
                videoId = episode.id,
                season = episode.season,
                episode = episode.episode,
            )
            episodeStreamsPanelState = EpisodeStreamsPanelState(showStreams = true, selectedEpisode = episode)
            showEpisodesPanel = true
            showSourcesPanel = false
            controlsVisible = false
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = navBottom + 24.dp),
    ) {
        // Title, small info line, description
        item(key = "portrait-header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                Text(
                    text = title,
                    color = tokens.colors.textPrimary,
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (isSeries && currentSeason != null && currentEpisode != null) {
                    val episodeName = activeEpisodeTitle?.takeIf { it.isNotBlank() }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "S$currentSeason E$currentEpisode" + (episodeName?.let { " • $it" } ?: ""),
                        color = tokens.colors.textSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val infoParts = buildList {
                    meta?.ageRating?.takeIf { it.isNotBlank() }?.let { add(it) }
                    meta?.imdbRating?.takeIf { it.isNotBlank() }?.let { add("★ $it") }
                    meta?.genres.orEmpty().take(3).forEach { add(it) }
                }
                if (infoParts.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = infoParts.joinToString("  •  "),
                        color = tokens.colors.textMuted,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                val description = meta?.description?.takeIf { it.isNotBlank() }
                if (description != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = description,
                        color = tokens.colors.textSecondary,
                        fontSize = 16.sp,
                        lineHeight = 23.sp,
                        maxLines = if (descriptionExpanded) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { descriptionExpanded = !descriptionExpanded },
                    )
                }
            }
        }

        // Cast / Audio-Subs / Sources / Share
        item(key = "portrait-actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PortraitActionButton(
                    icon = Icons.Rounded.Cast,
                    label = "Cast",
                    enabled = castAvailable,
                    onClick = { playerController?.showCastDialog() },
                    modifier = Modifier.weight(1f),
                )
                Box(modifier = Modifier.weight(1f)) {
                    PortraitActionButton(
                        icon = Icons.Rounded.ClosedCaption,
                        label = "Audio/Subs",
                        enabled = true,
                        onClick = { audioMenuOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DropdownMenu(expanded = audioMenuOpen, onDismissRequest = { audioMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Audio") },
                            onClick = {
                                audioMenuOpen = false
                                refreshTracks()
                                showAudioModal = true
                            },
                        )
                        if (!isLiveTvPlayback) {
                            DropdownMenuItem(
                                text = { Text("Subtitles") },
                                onClick = {
                                    audioMenuOpen = false
                                    refreshTracks()
                                    showSubtitleModal = true
                                },
                            )
                        }
                    }
                }
                PortraitActionButton(
                    icon = Icons.Rounded.Dns,
                    label = "Sources",
                    enabled = !isLiveTvPlayback && activeVideoId != null,
                    onClick = { openSourcesPanel() },
                    modifier = Modifier.weight(1f),
                )
                PortraitActionButton(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    enabled = true,
                    onClick = {
                        val imdb = meta?.imdbId?.takeIf { it.isNotBlank() }
                            ?: parentMetaId.takeIf { it.startsWith("tt") }
                        val text = buildString {
                            append(title)
                            if (imdb != null) append("\nhttps://www.imdb.com/title/$imdb/")
                        }
                        share(text)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (isSeries) {
            // Series: all the episodes below
            item(key = "portrait-episodes-title") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Episodes",
                        color = tokens.colors.textPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 12.dp),
                    )
                    if (seasons.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            items(seasons, key = { it }) { season ->
                                EpisodeSeasonChip(
                                    label = seasonLabel(season),
                                    isSelected = selectedSeason == season,
                                    onClick = { selectedSeason = season },
                                )
                            }
                        }
                    }
                }
            }
            itemsIndexed(
                items = seasonEpisodes,
                key = { index, episode -> "${episode.season}:${episode.episode}:${episode.id}#$index" },
            ) { _, episode ->
                val isCurrent = episode.season == currentSeason && episode.episode == currentEpisode
                val episodeVideoId = buildPlaybackVideoId(
                    parentMetaId = parentMetaId,
                    seasonNumber = episode.season,
                    episodeNumber = episode.episode,
                    fallbackVideoId = episode.id,
                )
                val isWatched = progressByVideoId[episodeVideoId]?.isEffectivelyCompleted == true ||
                    WatchingState.isEpisodeWatched(
                        watchedKeys = watchedState.watchedKeys,
                        metaType = parentMetaType,
                        metaId = parentMetaId,
                        episode = episode,
                    )
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    EpisodeRow(
                        episode = episode,
                        isCurrent = isCurrent,
                        isWatched = isWatched,
                        blurUnwatchedEpisodes = metaScreenSettings.blurUnwatchedEpisodes,
                        onClick = { onEpisodeClick(episode) },
                    )
                }
            }
        } else {
            // Movies: cast and director
            val cast = meta?.cast.orEmpty()
            if (cast.isNotEmpty()) {
                item(key = "portrait-cast") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Cast",
                            color = tokens.colors.textPrimary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 14.dp),
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        ) {
                            items(cast.take(24)) { person ->
                                PortraitCastTile(person)
                            }
                        }
                    }
                }
            }
            val directors = meta?.director.orEmpty().filter { it.isNotBlank() }
            if (directors.isNotEmpty()) {
                item(key = "portrait-director") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 24.dp),
                    ) {
                        Text(
                            text = if (directors.size > 1) "Directors" else "Director",
                            color = tokens.colors.textMuted,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = directors.joinToString(", "),
                            color = tokens.colors.textPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PortraitActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.nuvio
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .height(76.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .background(tokens.colors.surfaceCard)
            .border(1.dp, tokens.colors.borderDefault, shape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tokens.colors.textPrimary,
            modifier = Modifier.size(26.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = tokens.colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PortraitCastTile(person: MetaPerson) {
    val tokens = MaterialTheme.nuvio
    Column(
        modifier = Modifier.width(92.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(tokens.colors.surfaceCard),
            contentAlignment = Alignment.Center,
        ) {
            val photo = person.photo?.takeIf { it.isNotBlank() }
            if (photo != null) {
                AsyncImage(
                    model = photo,
                    contentDescription = person.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = person.name,
                    tint = tokens.colors.textMuted,
                    modifier = Modifier.size(36.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = person.name,
            color = tokens.colors.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val role = person.role?.takeIf { it.isNotBlank() }
        if (role != null) {
            Text(
                text = role,
                color = tokens.colors.textMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
