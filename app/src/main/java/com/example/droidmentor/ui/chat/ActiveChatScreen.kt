package com.example.droidmentor.ui.chat

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ChatMessage
import com.example.core.NoConnectivityException
import com.example.core.OfflineException
import com.example.core.RateLimitExceededException
import com.example.core.ServiceUnavailableException
import com.example.core.UnauthenticatedException
import com.example.droidmentor.R
import com.example.droidmentor.ui.chat.components.MessageBubble
import com.example.droidmentor.ui.common.AppScaffold
import com.example.droidmentor.ui.theme.DroidMentorTheme

@Composable
fun ActiveChatScreen(
    viewModel: ActiveChatViewModel,
    onBack: () -> Unit,
) {
    ActiveChatScreenContent(
        state = viewModel.state.collectAsStateWithLifecycle().value,
        onSend = viewModel::send,
        onEdit = viewModel::edit,
        onDismissError = viewModel::dismissError,
        onRetry = viewModel::retry,
        onBack = onBack,
    )
}

@Composable
private fun ActiveChatScreenContent(
    state: ActiveChatState,
    onSend: (String) -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit = {},
    onEdit: (position: Int, newText: String) -> Unit = { _, _ -> },
) {
    // The position of the message being edited; survives rotation like the input's draft
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }

    AppScaffold(
        title = stringResource(R.string.active_chat_title),
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
        ) {
            MessageList(
                messages = state.messages,
                // No editing while waiting for a reply
                onEdit = if (state is ActiveChatState.Sending) null else { position -> editing = position },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            )
            if (state is ActiveChatState.Error) {
                ErrorBanner(
                    text = errorText(state.error),
                    onDismiss = onDismissError,
                    // Only a message without a reply can be sent again (not e.g. a failed load)
                    onRetry = onRetry.takeIf { state.messages.lastOrNull()?.isUser == true },
                )
            }
            InputBar(
                enabled = state !is ActiveChatState.Sending,
                sending = state is ActiveChatState.Sending,
                onSend = onSend,
            )
        }
    }

    editing?.let { position ->
        state.messages.getOrNull(position)?.let { message ->
            EditMessageDialog(
                initialText = message.text,
                onConfirm = { newText ->
                    editing = null
                    onEdit(position, newText)
                },
                onDismiss = { editing = null },
            )
        }
    }
}

/**
 * Edits a message of the conversation. Confirming replaces it, and every message after it, with
 * the edited message and the model's new reply.
 */
@Composable
private fun EditMessageDialog(
    initialText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.active_chat_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.active_chat_edit_warning),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(value = text, onValueChange = { text = it }, maxLines = 6)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) {
                Text(stringResource(R.string.active_chat_send))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.active_chat_edit_cancel))
            }
        },
    )
}

@Composable
private fun MessageList(
    messages: List<ChatMessage>,
    onEdit: ((position: Int) -> Unit)?,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }
    if (messages.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.active_chat_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(messages) { position, message ->
            MessageBubble(
                message = message,
                onEdit = if (message.isUser && onEdit != null) ({ onEdit(position) }) else null,
                onEditLabel = stringResource(R.string.active_chat_edit),
            )
        }
    }
}

@Composable
private fun InputBar(
    enabled: Boolean,
    sending: Boolean,
    onSend: (String) -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf("") }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.weight(1f),
            enabled = enabled,
            placeholder = { Text(stringResource(R.string.active_chat_input_hint)) },
            singleLine = false,
            maxLines = 4,
        )
        if (sending) {
            CircularProgressIndicator(modifier = Modifier.padding(8.dp))
        } else {
            IconButton(
                enabled = enabled && draft.isNotBlank(),
                onClick = {
                    val toSend = draft
                    draft = ""
                    onSend(toSend)
                },
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.active_chat_send),
                )
            }
        }
    }
}

@Composable
private fun ErrorBanner(text: String, onDismiss: () -> Unit, onRetry: (() -> Unit)?) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            if (onRetry != null) {
                Text(
                    text = stringResource(R.string.active_chat_retry),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .clickable(onClick = onRetry)
                        .padding(8.dp),
                )
            }
            Text(
                text = stringResource(R.string.active_chat_dismiss),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .clickable(onClick = onDismiss)
                    .padding(8.dp),
            )
        }
    }
}

/** The message shown to the user for each kind of failure, in the app's language. */
@Composable
private fun errorText(error: Throwable): String = stringResource(
    when (error) {
        is OfflineException -> R.string.error_offline
        is UnauthenticatedException -> R.string.active_chat_error_unauthenticated
        is NoConnectivityException -> R.string.active_chat_error_no_connectivity
        is RateLimitExceededException -> R.string.active_chat_error_rate_limit
        is ServiceUnavailableException -> R.string.active_chat_error_unavailable
        else -> R.string.active_chat_error_unexpected
    }
)

@Preview(name = "Idle · Light", showBackground = true)
@Preview(name = "Idle · Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ActiveChatIdlePreview() {
    DroidMentorTheme {
        ActiveChatScreenContent(
            state = ActiveChatState.Idle(
                listOf(
                    ChatMessage("Hello", isUser = true),
                    ChatMessage("Hi, I'm your Android mentor.", isUser = false),
                ),
            ),
            onSend = {},
            onDismissError = {},
            onBack = {},
        )
    }
}

@Preview(name = "Sending", showBackground = true)
@Composable
private fun ActiveChatSendingPreview() {
    DroidMentorTheme {
        ActiveChatScreenContent(
            state = ActiveChatState.Sending(
                listOf(ChatMessage("How do I use Jetpack Compose?", isUser = true)),
            ),
            onSend = {},
            onDismissError = {},
            onBack = {},
        )
    }
}

@Preview(name = "Error", showBackground = true)
@Composable
private fun ActiveChatErrorPreview() {
    DroidMentorTheme {
        ActiveChatScreenContent(
            state = ActiveChatState.Error(
                messages = listOf(ChatMessage("Ping", isUser = true)),
                error = RateLimitExceededException("Gemini request failed (429)"),
            ),
            onSend = {},
            onDismissError = {},
            onBack = {},
        )
    }
}

@Preview(name = "Empty", showBackground = true)
@Composable
private fun ActiveChatEmptyPreview() {
    DroidMentorTheme {
        ActiveChatScreenContent(
            state = ActiveChatState.Idle(emptyList()),
            onSend = {},
            onDismissError = {},
            onBack = {},
        )
    }
}
