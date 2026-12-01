package com.bingwascore.app.ui.updates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bingwascore.app.BuildConfig
import com.bingwascore.app.ui.components.GlassPill
import com.bingwascore.app.ui.glass.GlassCard
import com.bingwascore.app.ui.theme.DesignTokens
import com.bingwascore.app.updates.UpdateState

@Composable
fun CheckForUpdatesScreen(
    onBack: () -> Unit,
    viewModel: UpdatesViewModel = hiltViewModel()
) {
    val state by viewModel.updateState.collectAsStateWithLifecycle()
    val roles = DesignTokens.LocalBingwaRoles.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DesignTokens.Spacing.Md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Md)
    ) {
        Spacer(Modifier.height(DesignTokens.Spacing.Lg))

        // Current version card
        GlassCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(DesignTokens.Spacing.Md),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Current Version",
                    fontSize = DesignTokens.Typography.Body,
                    color = roles.textPrimary
                )
                Text(
                    text = BuildConfig.VERSION_NAME,
                    style = DesignTokens.Typography.Headline,
                    color = roles.textPrimary
                )
                Text(
                    text = "Build ${BuildConfig.VERSION_CODE}",
                    fontSize = DesignTokens.Typography.Caption,
                    color = roles.textSecondary
                )
            }
        }

        // Status pill
        when (state) {
            is UpdateState.Idle, UpdateState.Checking -> {
                GlassPill(
                    fill = roles.brand,
                    onClick = null
                ) {
                    Text(
                        text = if (state is UpdateState.Checking) "Checking..." else "Ready to check",
                        fontSize = DesignTokens.Typography.Caption,
                        color = roles.onBrand
                    )
                }
            }
            UpdateState.UpToDate -> {
                GlassPill(
                    fill = DesignTokens.Launch.lime,
                    onClick = null
                ) {
                    Text(
                        text = "Up to date",
                        fontSize = DesignTokens.Typography.Caption,
                        color = DesignTokens.Launch.ink
                    )
                }
            }
            is UpdateState.Available -> {
                GlassPill(
                    fill = roles.brand,
                    onClick = null
                ) {
                    Text(
                        text = "Update available",
                        fontSize = DesignTokens.Typography.Caption,
                        color = roles.onBrand
                    )
                }
            }
            is UpdateState.Downloading -> {
                val progress = (state as UpdateState.Downloading).progress
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GlassPill(
                        fill = roles.brand,
                        onClick = null
                    ) {
                        Text(
                            text = "Downloading $progress%",
                            fontSize = DesignTokens.Typography.Caption,
                            color = roles.onBrand
                        )
                    }
                    Spacer(Modifier.height(DesignTokens.Spacing.Sm))
                    CircularProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.size(DesignTokens.Spacing.Xl),
                        color = roles.brand
                    )
                }
            }
            UpdateState.Downloaded -> {
                GlassPill(
                    fill = DesignTokens.Launch.lime,
                    onClick = null
                ) {
                    Text(
                        text = "Downloaded — ready to install",
                        fontSize = DesignTokens.Typography.Caption,
                        color = DesignTokens.Launch.ink
                    )
                }
            }
            UpdateState.Installing -> {
                GlassPill(
                    fill = roles.brand,
                    onClick = null
                ) {
                    Text(
                        text = "Installing...",
                        fontSize = DesignTokens.Typography.Caption,
                        color = roles.onBrand
                    )
                }
            }
            is UpdateState.Error -> {
                GlassPill(
                    fill = roles.error,
                    onClick = null
                ) {
                    Text(
                        text = (state as UpdateState.Error).reason,
                        fontSize = DesignTokens.Typography.Caption,
                        color = roles.onError
                    )
                }
            }
        }

        // Changelog card (if available)
        if (state is UpdateState.Available) {
            val available = state as UpdateState.Available
            if (available.changelog.isNotEmpty()) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(DesignTokens.Spacing.Md)
                    ) {
                        Text(
                            text = "What's New",
                            fontSize = DesignTokens.Typography.Subhead,
                            color = roles.textPrimary
                        )
                        Spacer(Modifier.height(DesignTokens.Spacing.Xs))
                        available.changelog.forEach { line ->
                            Text(
                                text = "• $line",
                                fontSize = DesignTokens.Typography.Caption,
                                color = roles.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (state) {
                is UpdateState.Idle, UpdateState.UpToDate, is UpdateState.Error -> {
                    GlassPill(
                        fill = roles.brand,
                        onClick = { viewModel.checkForUpdates() }
                    ) {
                        Text(
                            text = "Check now",
                            fontSize = DesignTokens.Typography.Caption,
                            color = roles.onBrand
                        )
                    }
                }
                UpdateState.Checking -> {
                    GlassPill(
                        fill = roles.surfaceLow,
                        onClick = null
                    ) {
                        Text(
                            text = "Checking...",
                            fontSize = DesignTokens.Typography.Caption,
                            color = roles.textSecondary
                        )
                    }
                }
                is UpdateState.Available -> {
                    GlassPill(
                        fill = roles.brand,
                        onClick = { viewModel.downloadUpdate() }
                    ) {
                        Text(
                            text = "Download",
                            fontSize = DesignTokens.Typography.Caption,
                            color = roles.onBrand
                        )
                    }
                }
                is UpdateState.Downloading -> {
                    GlassPill(
                        fill = roles.surfaceLow,
                        onClick = null
                    ) {
                        Text(
                            text = "Downloading...",
                            fontSize = DesignTokens.Typography.Caption,
                            color = roles.textSecondary
                        )
                    }
                }
                UpdateState.Downloaded -> {
                    GlassPill(
                        fill = DesignTokens.Launch.lime,
                        onClick = { viewModel.installUpdate(context) }
                    ) {
                        Text(
                            text = "Install",
                            fontSize = DesignTokens.Typography.Caption,
                            color = DesignTokens.Launch.ink
                        )
                    }
                }
                UpdateState.Installing -> {
                    GlassPill(
                        fill = roles.surfaceLow,
                        onClick = null
                    ) {
                        Text(
                            text = "Installing...",
                            fontSize = DesignTokens.Typography.Caption,
                            color = roles.textSecondary
                        )
                    }
                }
            }

            if (state is UpdateState.Error) {
                GlassPill(
                    fill = roles.brand,
                    onClick = { viewModel.checkForUpdates() }
                ) {
                    Text(
                        text = "Retry",
                        fontSize = DesignTokens.Typography.Caption,
                        color = roles.onBrand
                    )
                }
            }
        }

        Spacer(Modifier.height(DesignTokens.Spacing.Lg))
    }
}
