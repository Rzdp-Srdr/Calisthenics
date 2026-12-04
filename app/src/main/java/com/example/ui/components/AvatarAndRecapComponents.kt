package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.domain.ComebackRecapData
import com.example.domain.XpProgressionEngine
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse

@Composable
fun AthleteAvatarBadge(
    photoUrl: String,
    avatarId: String,
    nickname: String,
    xp: Long,
    adminRole: Boolean,
    sizeDp: Dp = 56.dp,
    showXpBelow: Boolean = true,
    modifier: Modifier = Modifier
) {
    val preset = XpProgressionEngine.PRESET_AVATARS.firstOrNull { it.id == avatarId }
        ?: XpProgressionEngine.PRESET_AVATARS.first()
    val borderColor = if (adminRole) ChampionGold else ElectricCyan

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                modifier = Modifier
                    .size(sizeDp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (adminRole) {
                                listOf(Color(0xFF3A2A00), Color(0xFF1D1500))
                            } else {
                                listOf(Color(0xFF0B2A3C), Color(0xFF0E1726))
                            }
                        )
                    )
                    .border(2.dp, borderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (photoUrl.isNotBlank()) {
                    val model: Any = if (photoUrl.startsWith("content://") || photoUrl.startsWith("file://")) {
                        Uri.parse(photoUrl)
                    } else {
                        photoUrl
                    }
                    AsyncImage(
                        model = model,
                        contentDescription = "$nickname profile picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Text(
                        text = preset.glyph,
                        fontSize = (sizeDp.value * 0.44f).sp
                    )
                }
            }
            if (adminRole) {
                Surface(
                    color = ChampionGold,
                    shape = CircleShape,
                    modifier = Modifier.size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Verified,
                            contentDescription = "Verified Admin",
                            tint = Color(0xFF281900),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        if (showXpBelow) {
            Surface(
                color = if (adminRole) ChampionGold.copy(alpha = 0.18f) else ElectricCyan.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50),
                modifier = Modifier.border(
                    1.dp,
                    if (adminRole) ChampionGold.copy(alpha = 0.6f) else ElectricCyan.copy(alpha = 0.5f),
                    RoundedCornerShape(50)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        Icons.Default.Bolt,
                        contentDescription = null,
                        tint = ChampionGold,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "$xp XP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (adminRole) ChampionGold else ElectricCyan
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeBackRecapDialog(
    recap: ComebackRecapData,
    onDismiss: () -> Unit,
    onStartWorkout: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .border(1.5.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .testTag("welcome_back_recap_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ChampionGold.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ChampionGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome back, ${recap.athleteName}!",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = ElectricCyan
                        )
                        Text(
                            text = "${recap.awayDurationLabel} • Coach Arjun saved your training highlights",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Key Metrics Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecapStatTile("Workouts", "${recap.totalWorkouts}", ElectricCyan, Modifier.weight(1f))
                    RecapStatTile("Clean Reps", "${recap.totalReps}", EmeraldPulse, Modifier.weight(1f))
                    RecapStatTile("Total XP", "${recap.currentXp}", ChampionGold, Modifier.weight(1f))
                }

                Surface(
                    color = ChampionGold.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = ChampionGold)
                        Text(
                            text = "Streak Peak: ${recap.streakDays} days • Keep going today for bonus XP!",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ChampionGold
                        )
                    }
                }

                if (recap.unlockedSkills.isNotEmpty()) {
                    Text(
                        "Unlocked Skills & Milestones",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recap.unlockedSkills.forEach { sk ->
                            Surface(
                                color = EmeraldPulse.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.border(1.dp, EmeraldPulse.copy(alpha = 0.45f), RoundedCornerShape(50))
                            ) {
                                Text(
                                    text = sk,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldPulse,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    "Special Training Moment Highlights",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ElectricCyan
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recap.highlightClips.forEach { clip ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ElectricCyan)
                                Text(clip, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Close")
                    }
                    Button(
                        onClick = {
                            onDismiss()
                            onStartWorkout()
                        },
                        modifier = Modifier.weight(1.4f).height(48.dp).testTag("recap_start_workout_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
                    ) {
                        Text("RESUME TRAINING", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
