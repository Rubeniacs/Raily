package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.AppDestination
import com.example.domain.AppLanguage
import com.example.ui.MeridianViewModel
import com.example.ui.components.HairlineDivider
import com.example.ui.components.NewsprintBackdrop
import com.example.ui.components.OpenSourceFeedsSheet
import com.example.ui.editorial.BriefingScreen
import com.example.ui.editorial.EditorialArticleReaderSheet
import com.example.ui.editorial.ExploreScreen
import com.example.ui.editorial.LibraryScreen
import com.example.ui.general.AlertEngineSheet
import com.example.ui.general.ArticleReaderSheet
import com.example.ui.general.QuestionDetailSheet
import com.example.ui.personal.InterestProfileSheet
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.MeridianTheme
import java.util.Calendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("raily_theme_prefs", MODE_PRIVATE)
        val defaultBedtime = Calendar.getInstance().get(Calendar.HOUR_OF_DAY).let { it >= 18 || it < 6 }
        val initialBedtime = if (prefs.contains("is_bedtime")) prefs.getBoolean("is_bedtime", defaultBedtime) else defaultBedtime
        applyEdgeToEdge(initialBedtime)
        setContent {
            var isBedtime by remember { mutableStateOf(initialBedtime) }
            SideEffect { applyEdgeToEdge(isBedtime) }
            MeridianTheme(isBedtime = isBedtime) {
                MeridianApp(
                    isBedtime = isBedtime,
                    onToggleBedtime = {
                        isBedtime = !isBedtime
                        prefs.edit().putBoolean("is_bedtime", isBedtime).apply()
                    }
                )
            }
        }
    }

    private fun applyEdgeToEdge(isBedtime: Boolean) {
        val style = if (isBedtime) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}

@Composable
fun MeridianApp(
    isBedtime: Boolean,
    onToggleBedtime: () -> Unit,
    viewModel: MeridianViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.destination != AppDestination.BRIEFING) {
        viewModel.selectDestination(AppDestination.BRIEFING)
    }

    NewsprintBackdrop {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                BroadsheetThreeTabBar(
                    language = state.language,
                    activeDestination = state.destination,
                    savedCount = state.savedEditorialIds.size,
                    onSelectDestination = viewModel::selectDestination
                )
            }
        ) { innerPadding ->
            Crossfade(
                targetState = state.destination,
                modifier = Modifier.fillMaxSize(),
                label = "primary_destination_crossfade"
            ) { dest ->
                when (dest) {
                    AppDestination.BRIEFING -> BriefingScreen(
                        state = state,
                        isBedtime = isBedtime,
                        onToggleBedtime = onToggleBedtime,
                        onSelectLanguage = viewModel::selectLanguage,
                        contentPadding = innerPadding,
                        onSelectEnvironment = viewModel::selectBriefingEnvironment,
                        onToggleCadence = viewModel::toggleCadenceFilter,
                        onSearchChange = viewModel::updateSearchQuery,
                        onOpenEditorialArticle = viewModel::openEditorialArticle,
                        onToggleSaveEditorial = viewModel::toggleSavedEditorial,
                        onOpenLiveArticle = viewModel::openLiveArticle,
                        onRefreshFeeds = viewModel::refreshFeeds,
                        onOpenSourcesSheet = { viewModel.setShowSourcesSheet(true) }
                    )

                    AppDestination.EXPLORE -> ExploreScreen(
                        state = state,
                        isBedtime = isBedtime,
                        onToggleBedtime = onToggleBedtime,
                        onSelectLanguage = viewModel::selectLanguage,
                        contentPadding = innerPadding,
                        onOpenEditorialArticle = viewModel::openEditorialArticle,
                        onSelectElectionRegion = viewModel::selectElectionRegion,
                        onSelectEra = viewModel::selectHistoricalEra,
                        onOpenLibraryQueryChange = viewModel::updateOpenLibraryQuery,
                        onOpenLibrarySearch = viewModel::searchOpenLibrary,
                        onOpenLibraryClear = viewModel::clearOpenLibrarySearch
                    )

                    AppDestination.LIBRARY -> LibraryScreen(
                        state = state,
                        isBedtime = isBedtime,
                        onToggleBedtime = onToggleBedtime,
                        onSelectLanguage = viewModel::selectLanguage,
                        contentPadding = innerPadding,
                        onOpenEditorialArticle = viewModel::openEditorialArticle,
                        onToggleSaveEditorial = viewModel::toggleSavedEditorial,
                        onToggleInterest = viewModel::toggleInterest,
                        onRefreshFeeds = viewModel::refreshFeeds,
                        onOpenSourcesSheet = { viewModel.setShowSourcesSheet(true) }
                    )
                }
            }
        }
    }

    // Long-form Original & Live Online Editorial Article Reader
    state.inspectedEditorialArticle?.let { article ->
        EditorialArticleReaderSheet(
            language = state.language,
            article = article,
            isSaved = state.savedEditorialIds.contains(article.id),
            fontScaleStep = state.articleReader.fontScaleStep,
            onAdjustFontScale = viewModel::adjustReaderFontScale,
            onToggleSave = { viewModel.toggleSavedEditorial(article.id) },
            onDismiss = viewModel::closeEditorialArticle,
            onOpenFullReader = { liveNews ->
                viewModel.closeEditorialArticle()
                viewModel.openLiveArticle(liveNews)
            }
        )
    }

    // Live GDELT DOC 2.0 Readability4J Reader
    if (state.articleReader.article != null) {
        ArticleReaderSheet(
            language = state.language,
            readerState = state.articleReader,
            onAdjustFontScale = viewModel::adjustReaderFontScale,
            onRetry = viewModel::retryLiveArticle,
            onDismiss = viewModel::closeLiveArticle
        )
    }

    state.inspectedQuestion?.let { question ->
        QuestionDetailSheet(
            language = state.language,
            question = question,
            openSource = state.openSource,
            isLive = state.liveQuestionIds.contains(question.id),
            isSaved = state.savedQuestionIds.contains(question.id),
            onToggleSave = { viewModel.toggleSavedQuestion(question.id) },
            onDismiss = { viewModel.inspectQuestion(null) }
        )
    }

    if (state.showAlertSettings) {
        AlertEngineSheet(
            language = state.language,
            rules = state.alertRules,
            onUpdateRule = viewModel::updateAlertRule,
            onResetRules = viewModel::resetAlertRules,
            onDismiss = { viewModel.setShowAlertSettings(false) }
        )
    }

    if (state.showProfileSheet) {
        InterestProfileSheet(
            language = state.language,
            interests = state.interests,
            onToggleInterest = viewModel::toggleInterest,
            onDismiss = { viewModel.setShowProfileSheet(false) }
        )
    }

    if (state.showSourcesSheet) {
        OpenSourceFeedsSheet(
            language = state.language,
            feedStates = state.openSource.feedStates,
            isRefreshing = state.isRefreshingFeeds,
            onRefreshAll = viewModel::refreshFeeds,
            onDismiss = { viewModel.setShowSourcesSheet(false) }
        )
    }
}

/**
 * Three Primary Destinations per Master Architecture (Section 33): Briefing · Explore · Library.
 */
@Composable
private fun BroadsheetThreeTabBar(
    language: AppLanguage,
    activeDestination: AppDestination,
    savedCount: Int,
    onSelectDestination: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(p.paper)
            .navigationBarsPadding()
    ) {
        HairlineDivider(color = p.ruleStrong.copy(alpha = 0.35f), thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BroadsheetDestTab(
                label = if (isId) AppDestination.BRIEFING.labelId else AppDestination.BRIEFING.labelEn,
                selected = activeDestination == AppDestination.BRIEFING,
                badgeCount = 0,
                icon = if (activeDestination == AppDestination.BRIEFING) Icons.Rounded.Newspaper else Icons.Outlined.Newspaper,
                onClick = { onSelectDestination(AppDestination.BRIEFING) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_general")
            )
            Box(modifier = Modifier.width(0.85.dp).height(24.dp).background(p.rule))
            BroadsheetDestTab(
                label = if (isId) AppDestination.EXPLORE.labelId else AppDestination.EXPLORE.labelEn,
                selected = activeDestination == AppDestination.EXPLORE,
                badgeCount = 0,
                icon = if (activeDestination == AppDestination.EXPLORE) Icons.Rounded.Explore else Icons.Outlined.Explore,
                onClick = { onSelectDestination(AppDestination.EXPLORE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_explore")
            )
            Box(modifier = Modifier.width(0.85.dp).height(24.dp).background(p.rule))
            BroadsheetDestTab(
                label = if (isId) AppDestination.LIBRARY.labelId else AppDestination.LIBRARY.labelEn,
                selected = activeDestination == AppDestination.LIBRARY,
                badgeCount = savedCount,
                icon = if (activeDestination == AppDestination.LIBRARY) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories,
                onClick = { onSelectDestination(AppDestination.LIBRARY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_personal")
            )
        }
    }
}

@Composable
private fun BroadsheetDestTab(
    label: String,
    selected: Boolean,
    badgeCount: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    Column(
        modifier = modifier
            .height(56.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.50f)
                .height(2.5.dp)
                .background(if (selected) p.mastheadRed else Color.Transparent)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) p.mastheadRed else p.inkMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.7.sp,
                        fontSize = 10.sp
                    ),
                    color = if (selected) p.inkPrimary else p.inkMuted
                )
                if (badgeCount > 0) {
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "($badgeCount)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = p.mastheadRed
                    )
                }
            }
        }
    }
}
