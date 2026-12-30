package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MeridianViewModel
import com.example.ui.components.NewsprintBackdrop
import com.example.ui.editorial.BriefingScreen
import com.example.ui.editorial.EditorialArticleReaderSheet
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

    NewsprintBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.statusBars
            ) { innerPadding ->
                // Single-Page Continuous Vertical Feed (v2.0.0 body + upgraded The Raily masthead)
                BriefingScreen(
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
                    onOpenSourcesSheet = { viewModel.setShowSourcesSheet(true) }
                )
            }

            // Protective status-bar scrim so scrolling content never clashes with clock/signal icons
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(p.paperElevated.copy(alpha = if (p.isDark) 0.90f else 0.86f))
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
