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
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.rounded.AutoStories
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
import com.example.domain.AppLanguage
import com.example.domain.PrimaryTab
import com.example.ui.MeridianViewModel
import com.example.ui.components.HairlineDivider
import com.example.ui.components.NewsprintBackdrop
import com.example.ui.components.OpenSourceFeedsSheet
import com.example.ui.general.AlertEngineSheet
import com.example.ui.general.ArticleReaderSheet
import com.example.ui.general.GeneralScreen
import com.example.ui.general.QuestionDetailSheet
import com.example.ui.personal.InterestProfileSheet
import com.example.ui.personal.PersonalScreen
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.MeridianTheme
import java.util.Calendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialBedtime = Calendar.getInstance().get(Calendar.HOUR_OF_DAY).let { it >= 18 || it < 6 }
        applyEdgeToEdge(initialBedtime)
        setContent {
            var isBedtime by remember { mutableStateOf(initialBedtime) }
            SideEffect { applyEdgeToEdge(isBedtime) }
            MeridianTheme(isBedtime = isBedtime) {
                MeridianApp(
                    isBedtime = isBedtime,
                    onToggleBedtime = { isBedtime = !isBedtime }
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

    BackHandler(enabled = state.activeTab == PrimaryTab.PERSONAL) {
        viewModel.selectTab(PrimaryTab.GENERAL)
    }

    NewsprintBackdrop {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                BroadsheetBottomBar(
                    language = state.language,
                    activeTab = state.activeTab,
                    savedCount = state.savedQuestionIds.size,
                    onSelectTab = viewModel::selectTab
                )
            }
        ) { innerPadding ->
            Crossfade(
                targetState = state.activeTab,
                modifier = Modifier.fillMaxSize(),
                label = "primary_tab_crossfade"
            ) { tab ->
                when (tab) {
                    PrimaryTab.GENERAL -> GeneralScreen(
                        uiState = state,
                        isBedtime = isBedtime,
                        onToggleBedtime = onToggleBedtime,
                        onSelectLanguage = viewModel::selectLanguage,
                        contentPadding = innerPadding,
                        onSelectHorizon = viewModel::selectHorizon,
                        onSearchChange = viewModel::updateSearchQuery,
                        onInspectQuestion = viewModel::inspectQuestion,
                        onToggleSaveQuestion = viewModel::toggleSavedQuestion,
                        onToggleAlertDomain = viewModel::toggleAlertDomainEnabled,
                        onOpenAlertSettings = { viewModel.setShowAlertSettings(true) },
                        onSelectElectionRegion = viewModel::selectElectionRegion,
                        onRefreshFeeds = viewModel::refreshFeeds,
                        onOpenSourcesSheet = { viewModel.setShowSourcesSheet(true) },
                        onOpenLiveArticle = viewModel::openLiveArticle
                    )

                    PrimaryTab.PERSONAL -> PersonalScreen(
                        state = state,
                        isBedtime = isBedtime,
                        onToggleBedtime = onToggleBedtime,
                        onSelectLanguage = viewModel::selectLanguage,
                        contentPadding = innerPadding,
                        onSetShowBestsellers = viewModel::setShowBestsellers,
                        onSelectEra = viewModel::selectHistoricalEra,
                        onToggleSaveBook = viewModel::toggleSavedBook,
                        onInspectQuestion = viewModel::inspectQuestion,
                        onToggleSaveQuestion = viewModel::toggleSavedQuestion,
                        onOpenProfile = { viewModel.setShowProfileSheet(true) },
                        onOpenLibraryQueryChange = viewModel::updateOpenLibraryQuery,
                        onOpenLibrarySearch = viewModel::searchOpenLibrary,
                        onOpenLibraryClear = viewModel::clearOpenLibrarySearch
                    )
                }
            }
        }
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

    if (state.articleReader.article != null) {
        ArticleReaderSheet(
            language = state.language,
            readerState = state.articleReader,
            onAdjustFontScale = viewModel::adjustReaderFontScale,
            onRetry = viewModel::retryLiveArticle,
            onDismiss = viewModel::closeLiveArticle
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

@Composable
private fun BroadsheetBottomBar(
    language: AppLanguage,
    activeTab: PrimaryTab,
    savedCount: Int,
    onSelectTab: (PrimaryTab) -> Unit,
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
                .height(54.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BroadsheetFooterTab(
                label = if (isId) "BERITA" else "FRONT PAGE",
                selected = activeTab == PrimaryTab.GENERAL,
                badgeCount = 0,
                icon = if (activeTab == PrimaryTab.GENERAL) Icons.Rounded.Newspaper else Icons.Outlined.Newspaper,
                onClick = { onSelectTab(PrimaryTab.GENERAL) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_general")
            )
            Box(
                modifier = Modifier
                    .width(0.85.dp)
                    .height(26.dp)
                    .background(p.rule)
            )
            BroadsheetFooterTab(
                label = if (isId) "PERSONAL" else "PERSONAL",
                selected = activeTab == PrimaryTab.PERSONAL,
                badgeCount = savedCount,
                icon = if (activeTab == PrimaryTab.PERSONAL) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories,
                onClick = { onSelectTab(PrimaryTab.PERSONAL) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_personal")
            )
        }
    }
}

@Composable
private fun BroadsheetFooterTab(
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
            .height(54.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(2.5.dp)
                .background(if (selected) p.mastheadRed else Color.Transparent)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) p.mastheadRed else p.inkMuted,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = 1.sp,
                    fontSize = 11.sp
                ),
                color = if (selected) p.inkPrimary else p.inkMuted
            )
            if (badgeCount > 0) {
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "($badgeCount)",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = p.mastheadRed
                )
            }
        }
    }
}
