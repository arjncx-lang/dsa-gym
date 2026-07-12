package com.oneandonly.dsagym.games.common

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GenericGameScreen(
    game: GameDefinition,
    application: Application,
    onBack: () -> Unit
) {
    val viewModel = rememberGenericGameViewModel(application, game)
    val state by viewModel.uiState.collectAsState()

    if (state.sessionComplete) {
        SessionCompleteScreen(
            solved = state.sessionSolved,
            total = state.sessionAttempted,
            onContinue = viewModel::startNewSession,
            onDone = onBack
        )
        return
    }

    GameScaffold(
        title = game.title,
        load = game.load,
        combo = state.combo,
        sessionSolved = state.sessionSolved,
        sessionAttempted = state.sessionAttempted,
        soundMuted = state.soundMuted,
        onMuteToggle = viewModel::onMuteToggle,
        onGhostClick = viewModel::onOpenGhost,
        onExpandClick = viewModel::onOpenExpand,
        onBack = onBack
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val q = state.question

            // Code first, then the memory it produces. That order is the lesson: the line is
            // what he must learn to read, the boxes are only what the line does.
            q.codeLines?.let { lines ->
                SectionLabel("The code")
                CodeBlock(lines)
                Spacer(modifier = Modifier.height(16.dp))
            }

            q.memoryBoxes?.let { boxes ->
                SectionLabel("Memory")
                MemoryBoxRow(boxes)
                Spacer(modifier = Modifier.height(20.dp))
            }

            q.visualArray?.let { array ->
                ArrayShelf(array, q.visualEmojis)
                Spacer(modifier = Modifier.height(20.dp))
            }

            Text(
                text = q.prompt,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (state.feedback != null) {
                WrongAnswerBreakdown(
                    memoryState = state.feedback!!.memoryState,
                    missedStep = state.feedback!!.missedStep,
                    correctAnswer = state.feedback!!.correctAnswer,
                    yourAnswer = state.feedback!!.yourAnswer,
                    whyYourAnswerIsWrong = state.feedback!!.whyYourAnswerIsWrong,
                    onContinue = viewModel::dismissFeedback
                )
            } else {
                OptionsList(options = q.options, onSelect = viewModel::onAnswer)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (state.showInvisibleSteps) {
        InvisibleStepsSheet(
            title = game.title,
            steps = state.question.invisibleSteps.map { InvisibleStep(it) },
            onDismiss = viewModel::onCloseGhost
        )
    }

    if (state.showExpand) {
        ExpandSubstitutionSheet(
            steps = state.question.substitutionSteps.map { SubstitutionStep(it) },
            onDismiss = viewModel::onCloseExpand
        )
    }
}

/**
 * Array slots. Index numbers are deliberately not printed: counting the position from 0 is
 * the muscle being trained. The emoji make each slot a distinct object to hold in mind.
 */
@Composable
private fun ArrayShelf(array: List<Int>, emojis: List<String>?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.Center
    ) {
        array.forEachIndexed { index, value ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 3.dp)
            ) {
                emojis?.getOrNull(index)?.let {
                    Text(it, fontSize = 18.sp, modifier = Modifier.padding(bottom = 2.dp))
                }
                Card(
                    modifier = Modifier.size(52.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            value.toString(),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
    )
}

@Composable
private fun MemoryBoxRow(boxes: List<MemoryBox>) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.Center
    ) {
        boxes.forEach { box ->
            Card(
                modifier = Modifier.padding(horizontal = 6.dp).width(90.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(box.emoji, fontSize = 24.sp)
                    Text(
                        box.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Text(
                        box.value,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeBlock(lines: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        lines.forEach { line ->
            Text(
                line,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun OptionsList(options: List<String>, onSelect: (String) -> Unit) {
    // Long answers (English sentences, code lines) need full width to stay readable.
    val stacked = options.any { it.length > 12 }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (stacked) {
            options.forEach { option ->
                OptionCard(option, Modifier.fillMaxWidth(), onSelect)
            }
        } else {
            options.chunked(2).forEach { rowOptions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowOptions.forEach { option ->
                        OptionCard(option, Modifier.weight(1f), onSelect)
                    }
                    if (rowOptions.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Quiet surface with a hairline border. A grid of saturated blocks is what made this tiring. */
@Composable
private fun OptionCard(option: String, modifier: Modifier, onSelect: (String) -> Unit) {
    Card(
        modifier = modifier.clickable { onSelect(option) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                option,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}
