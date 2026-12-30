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
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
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
import com.example.ui.editorial.BriefingScreen
import com.example.ui.editorial.EditorialArticleReaderSheet
import com.example.ui.editorial.ExploreScreen
import com.example.ui.editorial.LibraryScreen
import com.example.ui.editorial.V2BriefingDossierSheet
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
    val p = LocalRailyPaper.current

    BackHandler(enabled = state.destination != AppDestination.BRIEFING) {
        viewModel.selectDestination(AppDestination.BRIEFING)
    }

    NewsprintBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.statusBars,
                bottomBar = {
                    RefinedEditorialBottomBar(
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
                            onOpenV2Item = viewModel::openV2Item,
                            onToggleSaveEditorial = viewModel::toggleSavedEditorial,
                            onOpenLiveArticle = viewModel::openLiveArticle,
                            onRefreshFeeds = viewModel::refreshFeeds,
                            onOpenSourcesSheet = {}
                        )

                        AppDestination.EXPLORE -> ExploreScreen(
                            state = state,
                            isBedtime = isBedtime,
                            onToggleBedtime = onToggleBedtime,
                            onSelectLanguage = viewModel::selectLanguage,
                            contentPadding = innerPadding,
                            onOpenEditorialArticle = viewModel::openEditorialArticle,
                            onOpenV2Item = viewModel::openV2Item,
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
                            onOpenV2Item = viewModel::openV2Item,
                            onToggleSaveEditorial = viewModel::toggleSavedEditorial,
                            onToggleInterest = viewModel::toggleInterest,
                            onRefreshFeeds = viewModel::refreshFeeds,
                            onOpenSourcesSheet = {}
                        )
                    }
                }
            }

            // Protective status-bar scrim so scrolling content never clashes with system clock/icons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(p.paper.copy(alpha = if (p.isDark) 0.90f else 0.88f))
                    .statusBarsPadding()
            )
        }
    }

    state.inspectedV2Item?.let { item ->
        V2BriefingDossierSheet(
            language = state.language,
            item = item,
            isSaved = state.savedEditorialIds.contains(item.id),
            existingNote = state.researchNotes[item.id],
            relatedItems = state.v2Edition.items.filter { it.id != item.id },
            fontScaleStep = state.articleReader.fontScaleStep,
            onAdjustFontScale = viewModel::adjustReaderFontScale,
            onToggleSave = { viewModel.toggleSavedEditorial(item.id) },
            onSaveNote = { text, links -> viewModel.saveResearchNote(item.id, text, links) },
            onDismiss = viewModel::closeV2Item,
            onOpenFullReader = { liveNews ->
                viewModel.closeV2Item()
                viewModel.openLiveArticle(liveNews)
            }
        )
    }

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
}

/**
 * Refined modern editorial 3-tab bottom navigation bar:
 * Comfortable height, smooth rounded active icon pill, crisp typography, saved badge pill,
 * and generous breathing room above Android's system navigation bar.
 */
@Composable
private fun RefinedEditorialBottomBar(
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
            .background(p.paperElevated.copy(alpha = 0.97f))
            .navigationBarsPadding()
    ) {
        HairlineDivider(color = p.ruleStrong.copy(alpha = 0.45f), thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RefinedBottomNavItem(
                label = if (isId) AppDestination.BRIEFING.labelId else AppDestination.BRIEFING.labelEn,
                selected = activeDestination == AppDestination.BRIEFING,
                badgeCount = 0,
                icon = if (activeDestination == AppDestination.BRIEFING) Icons.Rounded.Newspaper else Icons.Outlined.Newspaper,
                onClick = { onSelectDestination(AppDestination.BRIEFING) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_general")
            )
            RefinedBottomNavItem(
                label = if (isId) AppDestination.EXPLORE.labelId else AppDestination.EXPLORE.labelEn,
                selected = activeDestination == AppDestination.EXPLORE,
                badgeCount = 0,
                icon = if (activeDestination == AppDestination.EXPLORE) Icons.Rounded.Explore else Icons.Outlined.Explore,
                onClick = { onSelectDestination(AppDestination.EXPLORE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_explore")
            )
            RefinedBottomNavItem(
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
private fun RefinedBottomNavItem(
    label: String,
    selected: Boolean,
    badgeCount: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) p.mastheadRed.copy(alpha = 0.16f) else Color.Transparent)
                .padding(horizontal = 18.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) p.mastheadRed else p.inkSecondary,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                    letterSpacing = 0.3.sp
                ),
                color = if (selected) p.inkPrimary else p.inkMuted,
                maxLines = 1
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(p.mastheadRed)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$badgeCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                }
            }
        }
    }
}
