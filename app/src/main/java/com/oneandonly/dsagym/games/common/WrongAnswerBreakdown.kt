package com.oneandonly.dsagym.games.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * A wrong answer is a diagnosis, not a buzzer.
 *
 * The order here is deliberate. The player is told what THEIR answer meant before they are told
 * the right one, because the thing worth fixing is the step of their own reasoning that broke, and
 * that is the one thing a bare "wrong, it was 23" can never teach.
 */
@Composable
fun WrongAnswerBreakdown(
    memoryState: String,
    missedStep: String,
    correctAnswer: String,
    yourAnswer: String,
    whyYourAnswerIsWrong: String,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
            .padding(20.dp)
    ) {
        Text(
            "❌  You said $yourAnswer",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error
        )
        if (whyYourAnswerIsWrong.isNotBlank()) {
            Text(
                whyYourAnswerIsWrong,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        Text(
            "✅  $correctAnswer",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 14.dp)
        )
        Text(
            "🧠 $memoryState",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp)
        )
        Text(
            "👻 $missedStep",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 6.dp)
        )
        Button(onClick = onContinue, modifier = Modifier.padding(top = 16.dp)) {
            Text("Next")
        }
    }
}
