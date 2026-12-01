package com.bingwascore.app.ui.community

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.bingwascore.app.ui.components.GlassBottomSheet
import com.bingwascore.app.ui.glass.GlassCard
import com.bingwascore.app.ui.components.CircularHead
import com.bingwascore.app.ui.theme.DesignTokens
import com.bingwascore.app.util.screenEnter

@Composable
fun CommunityScreen(
    navController: NavController,
    viewModel: CommunityViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showComposeSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .screenEnter()
            .background(DesignTokens.LocalBingwaRoles.current.bg)
    ) {
        // S4.1 Back + "Community"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = DesignTokens.LocalBingwaRoles.current.textPrimary,
                modifier = Modifier
                    .size(24.dp)
                    .clickable { navController.popBackStack() }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Community",
                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // S4.2 Stats glass card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        KVRow(label = "Agents online", value = "${state.agentsOnline}")
                        Spacer(modifier = Modifier.height(8.dp))
                        KVRow(label = "Your rank", value = "#${state.yourRank}")
                        Spacer(modifier = Modifier.height(8.dp))
                        KVRow(label = "Streak", value = "${state.streakDays} day")
                    }
                }
            }

            // S4.3 Feed section header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Feed",
                        color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "+ Post",
                        color = DesignTokens.LocalBingwaRoles.current.brand,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { showComposeSheet = true }
                    )
                }
            }

            // S4.4 Three seeded posts
            itemsIndexed(state.posts) { index, post ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    PostRow(post = post, onLike = { viewModel.toggleLike(index) })
                }
            }
        }
    }

    if (showComposeSheet) {
        ComposePostSheet(
            onDismiss = { showComposeSheet = false },
            onPost = { text ->
                viewModel.addPost(text)
                showComposeSheet = false
            }
        )
    }
}

@Composable
private fun KVRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = DesignTokens.LocalBingwaRoles.current.textPrimary.copy(alpha = 0.5f),
            fontSize = 12.sp
        )
        Text(
            text = value,
            color = DesignTokens.LocalBingwaRoles.current.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PostRow(post: CommunityPost, onLike: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        // 36dp violet initials avatar
        CircularHead(
            initials = post.initials,
            backgroundColor = Color(0xFF7C3AED).copy(alpha = 0.14f),
            textColor = Color(0xFF7C3AED),
            size = 36.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = post.author,
                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = post.body,
                color = DesignTokens.LocalBingwaRoles.current.textPrimary.copy(alpha = 0.7f),
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            // Like row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable(onClick = onLike)
            ) {
                Icon(
                    imageVector = if (post.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (post.liked) Color(0xFF9F1239) else DesignTokens.LocalBingwaRoles.current.textPrimary.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${post.likes}",
                    color = if (post.liked) Color(0xFF9F1239) else DesignTokens.LocalBingwaRoles.current.textPrimary.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ComposePostSheet(onDismiss: () -> Unit, onPost: (String) -> Unit) {
    var text by remember { mutableStateOf("") }

    GlassBottomSheet(visible = true, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                "New post",
                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Share a tip or win with your fellow agents",
                color = DesignTokens.LocalBingwaRoles.current.textPrimary.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            val shape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(DesignTokens.LocalBingwaRoles.current.card)
                    .padding(14.dp)
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    textStyle = TextStyle(
                        color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                        fontSize = 14.sp
                    ),
                    cursorBrush = SolidColor(DesignTokens.LocalBingwaRoles.current.brand),
                    modifier = Modifier.fillMaxWidth()
                )
                if (text.isEmpty()) {
                    Text(
                        "What's on your mind?",
                        color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            val valid = text.isNotBlank()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    "Post",
                    color = if (valid) DesignTokens.LocalBingwaRoles.current.brand else DesignTokens.LocalBingwaRoles.current.textSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable(enabled = valid) { if (valid) onPost(text) }
                        .padding(8.dp)
                )
            }
        }
    }
}
