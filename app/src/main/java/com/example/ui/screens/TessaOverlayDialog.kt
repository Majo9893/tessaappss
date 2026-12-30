package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ChatMessage
import com.example.data.TessaUiState
import com.example.ui.components.TessaOrb
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusAlert

private val QUICK_COMMANDS = listOf(
    "Jaký je stav vozu?",
    "Otevři rádio",
    "Otevři OBD2 diagnostiku",
    "Spusť navigaci",
    "Přepni noční režim",
    "Další stanice"
)

@Composable
fun TessaOverlayDialog(
    state: TessaUiState,
    messages: List<ChatMessage>,
    voiceAmplitude: Float,
    isSpeaking: Boolean,
    onAsk: (String) -> Unit,
    onVoiceTrigger: () -> Unit,
    onStopVoice: () -> Unit,
    onClearChat: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHudPalette.current
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, state) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f),
                shape = RoundedCornerShape(22.dp),
                color = palette.bgGradientEnd,
                border = BorderStroke(1.5.dp, palette.accent.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left Voice Core Column
                    Column(
                        modifier = Modifier
                            .weight(0.30f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "TESSA",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.accent
                            )
                            Text(
                                text = "Česká AI asistentka",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onVoiceTrigger),
                            contentAlignment = Alignment.Center
                        ) {
                            TessaOrb(state = state, amplitude = voiceAmplitude, size = 148.dp)
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    shape = CircleShape,
                                    color = palette.accent,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onVoiceTrigger)
                                        .testTag("tessa_dialog_mic")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Mic, contentDescription = "Mluvit", tint = MaterialTheme.colorScheme.onPrimary)
                                    }
                                }
                                if (isSpeaking || state is TessaUiState.Listening) {
                                    Surface(
                                        shape = CircleShape,
                                        color = StatusAlert,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = onStopVoice)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Stop, contentDescription = "Zastavit hlas", tint = Color.White)
                                        }
                                    }
                                }
                            }
                            Text(
                                text = when (state) {
                                    is TessaUiState.Listening -> "Naslouchám..."
                                    is TessaUiState.Thinking -> "Zpracovávám dotaz..."
                                    is TessaUiState.Streaming -> "Odpovídám..."
                                    is TessaUiState.Speaking -> "Předčítám odpověď..."
                                    is TessaUiState.Error -> state.message
                                    is TessaUiState.Idle -> "Připravena (\"Tessa\")"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state is TessaUiState.Error) StatusAlert else palette.textMuted,
                                maxLines = 2
                            )
                        }
                    }

                    // Right Chat & Quick Actions Column
                    Column(
                        modifier = Modifier
                            .weight(0.70f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Hlasová komunikace & příkazy vozu",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Row {
                                IconButton(onClick = onClearChat) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Vymazat chat", tint = palette.textMuted)
                                }
                                IconButton(onClick = onDismiss, modifier = Modifier.testTag("tessa_dialog_close")) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_close), tint = palette.textPrimary)
                                }
                            }
                        }

                        // Chat History
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                ChatBubble(msg)
                            }
                            if (state is TessaUiState.Streaming) {
                                item {
                                    ChatBubble(
                                        ChatMessage(
                                            id = -1L,
                                            isUser = false,
                                            text = state.partialText
                                        )
                                    )
                                }
                            }
                        }

                        // Quick Czech Command Chips
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            items(QUICK_COMMANDS) { cmd ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.accent.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onAsk(cmd) }
                                ) {
                                    Text(
                                        text = cmd,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        // Input bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = {
                                    Text("Napište nebo řekněte dotaz pro Tessu...", color = palette.textMuted)
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.accent,
                                    unfocusedBorderColor = palette.panelBorder,
                                    focusedTextColor = palette.textPrimary,
                                    unfocusedTextColor = palette.textPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tessa_text_input")
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = palette.accent,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (inputText.isNotBlank()) {
                                            onAsk(inputText)
                                            inputText = ""
                                        }
                                    }
                                    .testTag("tessa_send_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Odeslat dotaz",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val palette = LocalHudPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (message.isUser) palette.accent.copy(alpha = 0.22f) else palette.bgDeep.copy(alpha = 0.72f),
            border = BorderStroke(
                1.dp,
                if (message.isUser) palette.accent.copy(alpha = 0.5f) else palette.panelBorder
            ),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary
                )
                if (!message.actionHint.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Akce spuštěna: ${message.actionHint}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accent
                    )
                }
            }
        }
    }
}
