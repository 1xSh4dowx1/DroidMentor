package com.example.droidmentor.ui.history

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.core.Conversation
import com.example.droidmentor.R
import com.example.droidmentor.ui.common.AppScaffold
import com.example.droidmentor.ui.common.MyCustomButton
import com.example.droidmentor.ui.theme.DroidMentorTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun ChatHistoryScreen(
    viewModel: ChatHistoryViewModel,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onOpenChat: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Reload every time the screen is shown again, e.g. after coming back from Active Chat.
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    ChatHistoryContent(
        state = viewModel.state,
        onBack = onBack,
        onNewChat = onNewChat,
        onOpenChat = onOpenChat,
        onRequestDelete = viewModel::requestDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onCancelDelete = viewModel::cancelDelete,
        modifier = modifier,
    )
}

@Composable
private fun ChatHistoryContent(
    state: ChatHistoryState,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onOpenChat: (Long) -> Unit,
    onRequestDelete: (Conversation) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        title = stringResource(R.string.chat_history_title),
        onBack = onBack,
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MyCustomButton(
                text = stringResource(R.string.chat_history_new_chat),
                icon = Icons.Default.Add,
                onClick = onNewChat,
            )
            if (state.error) {
                Text(
                    text = stringResource(R.string.chat_history_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (!state.isLoading && state.conversations.isEmpty() && !state.error) {
                Text(
                    text = stringResource(R.string.chat_history_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(state.conversations, key = { it.id }) { conversation ->
                    ConversationRow(
                        conversation = conversation,
                        onOpen = { onOpenChat(conversation.id) },
                        onDelete = { onRequestDelete(conversation) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    state.pendingDelete?.let {
        AlertDialog(
            onDismissRequest = onCancelDelete,
            title = { Text(stringResource(R.string.chat_history_delete_title)) },
            text = { Text(stringResource(R.string.chat_history_delete_message)) },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text(stringResource(R.string.chat_history_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelDelete) {
                    Text(stringResource(R.string.chat_history_cancel))
                }
            },
        )
    }
}

@Composable
private fun ConversationRow(
    conversation: Conversation,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val updated = remember(conversation.updatedAt) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(conversation.updatedAt))
    }
    ListItem(
        modifier = Modifier.clickable(onClick = onOpen),
        headlineContent = {
            Text(
                text = conversation.title.ifBlank { stringResource(R.string.chat_history_untitled) },
                // Two lines fit the model's short titles (cut at 30 characters); the ellipsis is only a safety net
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = { Text(updated) },
        trailingContent = {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.chat_history_delete),
                )
            }
        },
    )
}

private val previewConversations = listOf(
    Conversation(1, "How do I keep state across rotation?", 1_793_000_000_000),
    Conversation(2, "ViewModel vs rememberSaveable for a text field", 1_792_900_000_000),
    Conversation(3, "", 1_792_800_000_000),
)

@Preview(name = "List", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ChatHistoryListPreview() {
    DroidMentorTheme {
        ChatHistoryContent(
            state = ChatHistoryState(conversations = previewConversations, isLoading = false),
            onBack = {}, onNewChat = {}, onOpenChat = {},
            onRequestDelete = {}, onConfirmDelete = {}, onCancelDelete = {},
        )
    }
}

@Preview(name = "Empty", showBackground = true)
@Composable
private fun ChatHistoryEmptyPreview() {
    DroidMentorTheme {
        ChatHistoryContent(
            state = ChatHistoryState(isLoading = false),
            onBack = {}, onNewChat = {}, onOpenChat = {},
            onRequestDelete = {}, onConfirmDelete = {}, onCancelDelete = {},
        )
    }
}

@Preview(name = "Confirm delete", showBackground = true)
@Composable
private fun ChatHistoryDeletePreview() {
    DroidMentorTheme {
        ChatHistoryContent(
            state = ChatHistoryState(
                conversations = previewConversations,
                isLoading = false,
                pendingDelete = previewConversations.first(),
            ),
            onBack = {}, onNewChat = {}, onOpenChat = {},
            onRequestDelete = {}, onConfirmDelete = {}, onCancelDelete = {},
        )
    }
}
