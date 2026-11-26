package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.TournamentMatch
import com.example.ui.components.MatchCard
import com.example.ui.components.PrizePoolListDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.TournamentRulesDialog
import com.example.ui.state.MatchModeFilter
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOrange
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ChakraPetchFontFamily

@Composable
fun MatchesScreen(
    matches: List<TournamentMatch>,
    selectedFilter: MatchModeFilter,
    onFilterSelected: (MatchModeFilter) -> Unit,
    onJoinClick: (TournamentMatch) -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var prizePoolMatchId by rememberSaveable { mutableStateOf<Int?>(null) }
    var rulesMatchId by rememberSaveable { mutableStateOf<Int?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaObsidian)
    ) {
        val columns = if (maxWidth >= 680.dp) 2 else 1

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ArenaHeroBanner(totalMatches = matches.size)
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = stringResource(R.string.section_live_tournaments))
                    ModeFilterRow(
                        selectedFilter = selectedFilter,
                        onFilterSelected = onFilterSelected
                    )
                }
            }

            items(
                items = matches,
                key = { it.id }
            ) { match ->
                MatchCard(
                    match = match,
                    onJoinClick = { onJoinClick(match) },
                    onCopyFeedback = onCopyFeedback,
                    onPrizePoolClick = { prizePoolMatchId = match.id },
                    onRulesClick = { rulesMatchId = match.id }
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    val selectedPrizeMatch = prizePoolMatchId?.let { id -> matches.firstOrNull { it.id == id } }
    if (selectedPrizeMatch != null) {
        PrizePoolListDialog(
            match = selectedPrizeMatch,
            onDismiss = { prizePoolMatchId = null }
        )
    }

    val selectedRulesMatch = rulesMatchId?.let { id -> matches.firstOrNull { it.id == id } }
    if (selectedRulesMatch != null) {
        TournamentRulesDialog(
            match = selectedRulesMatch,
            onDismiss = { rulesMatchId = null }
        )
    }
}

@Composable
private fun ArenaHeroBanner(
    totalMatches: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_arena_hero),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ArenaObsidian.copy(alpha = 0.92f),
                            ArenaObsidian.copy(alpha = 0.50f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(18.dp)
                .widthIn(max = 260.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = ArenaEmerald.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, ArenaEmerald)
            ) {
                Text(
                    text = "LIVE • $totalMatches MATCHES",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = ArenaEmerald,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = stringResource(R.string.brand_header),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = ArenaTextPrimary
            )
            Text(
                text = stringResource(R.string.section_live_tournaments),
                style = MaterialTheme.typography.bodyMedium,
                color = ArenaTextMuted
            )
        }
    }
}

@Composable
private fun ModeFilterRow(
    selectedFilter: MatchModeFilter,
    onFilterSelected: (MatchModeFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MatchModeFilter.entries.forEach { filter ->
            val selected = filter == selectedFilter
            val label = if (filter == MatchModeFilter.ALL) {
                stringResource(R.string.filter_all)
            } else {
                filter.name
            }
            FilterChip(
                selected = selected,
                onClick = { onFilterSelected(filter) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = ArenaCard,
                    labelColor = ArenaTextMuted,
                    selectedContainerColor = ArenaOrange,
                    selectedLabelColor = Color.White
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = ArenaBorder,
                    selectedBorderColor = ArenaOrange
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("filter_chip_${filter.name.lowercase()}")
            )
        }
    }
}
