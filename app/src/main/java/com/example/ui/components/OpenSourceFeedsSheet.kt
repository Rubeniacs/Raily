package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.data.remote.FeedSourceId
import com.example.data.remote.FeedState
import com.example.domain.AppLanguage

/**
 * Intentionally empty UI stubs — Raily never exposes internal data plumbing,
 * active feed counters, or open-source infrastructure details to end users.
 */
@Composable
fun OpenSourceStatusBar(
    language: AppLanguage,
    feedStates: Map<FeedSourceId, FeedState>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Hidden by product requirement: zero how-it-works / source-counter UI
}

@Composable
fun OpenSourceFeedsSheet(
    language: AppLanguage,
    feedStates: Map<FeedSourceId, FeedState>,
    isRefreshing: Boolean,
    onRefreshAll: () -> Unit,
    onDismiss: () -> Unit
) {
    onDismiss()
}
