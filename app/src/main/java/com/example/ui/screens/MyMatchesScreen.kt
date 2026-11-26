package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.TournamentMatch
import com.example.ui.components.MatchCard
import com.example.ui.components.PrizePoolListDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.TournamentRulesDialog
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOrange
import com.example.ui.theme.ArenaOrangeContainer
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary

@Composable
fun MyMatchesScreen(
    joinedMatches: List<TournamentMatch>,
    onBrowseMatchesClick: () -> Unit,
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

        if (joinedMatches.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SectionHeader(title = stringResource(R.string.section_my_matches))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyMyMatchesCard(
                        onBrowseClick = onBrowseMatchesClick,
                        modifier = Modifier.widthIn(max = 420.dp)
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(title = stringResource(R.string.section_my_matches))
                }

                items(
                    items = joinedMatches,
                    key = { it.id }
                ) { match ->
                    MatchCard(
                        match = match,
                        onJoinClick = {},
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
    }

    val selectedPrizeMatch = prizePoolMatchId?.let { id -> joinedMatches.firstOrNull { it.id == id } }
    if (selectedPrizeMatch != null) {
        PrizePoolListDialog(
            match = selectedPrizeMatch,
            onDismiss = { prizePoolMatchId = null }
        )
    }

    val selectedRulesMatch = rulesMatchId?.let { id -> joinedMatches.firstOrNull { it.id == id } }
    if (selectedRulesMatch != null) {
        TournamentRulesDialog(
            match = selectedRulesMatch,
            onDismiss = { rulesMatchId = null }
        )
    }
}

@Composable
private fun EmptyMyMatchesCard(
    onBrowseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(ArenaOrangeContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = ArenaOrange,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = stringResource(R.string.empty_my_matches),
                style = MaterialTheme.typography.titleMedium,
                color = ArenaTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.empty_my_matches_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = ArenaTextMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onBrowseClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaOrange,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("browse_tournaments_button")
            ) {
                Text(
                    text = stringResource(R.string.browse_tournaments),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
