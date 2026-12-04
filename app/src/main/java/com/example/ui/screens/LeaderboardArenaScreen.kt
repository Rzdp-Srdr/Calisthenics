package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.local.ExerciseEntity
import com.example.data.remote.CalisthenicsLevel
import com.example.data.remote.ChallengeRoomDoc
import com.example.data.remote.FollowDoc
import com.example.data.remote.FriendRequestDoc
import com.example.data.remote.PublicProfileDoc
import com.example.data.remote.UserProfileDoc
import com.example.ui.components.AthleteAvatarBadge
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import kotlin.math.roundToInt

private val ARENA_ROULETTE_EXERCISES = listOf(
    "Standard Push-up",
    "Bodyweight Squat",
    "Pike Push-up",
    "Diamond Push-up",
    "Handstand Wall Hold",
    "Pull-up"
)

@Composable
fun LeaderboardArenaScreen(
    isGuestMode: Boolean,
    myProfile: UserProfileDoc?,
    leaderboard: List<PublicProfileDoc>,
    selectedTier: String,
    weeklyOnly: Boolean,
    incomingRequests: List<FriendRequestDoc>,
    outgoingRequests: List<FriendRequestDoc>,
    searchResults: List<PublicProfileDoc>,
    isSearching: Boolean,
    inspectedFollowers: List<FollowDoc>,
    inspectedFollowing: List<FollowDoc>,
    myFollowingUids: Set<String>,
    activeRoom: ChallengeRoomDoc?,
    availableExercises: List<ExerciseEntity>,
    onSelectTier: (String) -> Unit,
    onToggleWeekly: (Boolean) -> Unit,
    onSearchFriends: (String) -> Unit,
    onSendFriendRequest: (PublicProfileDoc) -> Unit,
    onRespondFriendRequest: (FriendRequestDoc, Boolean) -> Unit,
    onLoadFollowLists: (String) -> Unit,
    onToggleFollow: (PublicProfileDoc, Boolean) -> Unit,
    onStartQuickMatch: (CalisthenicsLevel) -> Unit,
    onCreateFriendRoom: () -> Unit,
    onJoinRoomCode: (String) -> Unit,
    onSwitchRoomToAiRival: (String) -> Unit,
    onChallengePlayer: (PublicProfileDoc) -> Unit,
    onLaunchLiveMatchCamera: (ChallengeRoomDoc, ExerciseEntity) -> Unit,
    onLeaveRoom: () -> Unit,
    onOpenGoogleSignInSettings: () -> Unit
) {
    var showAddFriends by remember { mutableStateOf(false) }
    var inspectedUser by remember { mutableStateOf<PublicProfileDoc?>(null) }
    var roomCodeDraft by remember { mutableStateOf("") }
    var quickMatchTier by remember {
        mutableStateOf(
            CalisthenicsLevel.fromId(myProfile?.level).let {
                if (it == CalisthenicsLevel.COMPLETE_BEGINNER) CalisthenicsLevel.BEGINNER else it
            }
        )
    }

    val pendingReqCount = incomingRequests.count { it.status == "PENDING" }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isGuestMode) Modifier.blur(18.dp) else Modifier)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header + Top-Corner "Add Friends" Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ChampionGold)
                            Text(
                                "Global Arena",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "Weekly & All-Time XP • Private-Camera Live Duels",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { showAddFriends = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = Color(0xFF001E28)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp).testTag("add_friends_button")
                    ) {
                        Icon(Icons.Default.GroupAdd, contentDescription = "Add Friends", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (pendingReqCount > 0) "Add Friends ($pendingReqCount)" else "Add Friends",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Live Multiplayer Match Lobby Card
                MultiplayerMatchCard(
                    activeRoom = activeRoom,
                    quickMatchTier = quickMatchTier,
                    roomCodeDraft = roomCodeDraft,
                    onRoomCodeChange = { roomCodeDraft = it.uppercase().take(12) },
                    onSelectQuickMatchTier = { quickMatchTier = it },
                    onStartQuickMatch = { onStartQuickMatch(quickMatchTier) },
                    onCreateFriendRoom = onCreateFriendRoom,
                    onJoinRoomCode = { onJoinRoomCode(roomCodeDraft) },
                    onSwitchToAiRival = { code -> onSwitchRoomToAiRival(code) },
                    onLaunchLiveMatch = { room ->
                        val matched = availableExercises.firstOrNull {
                            it.id == room.exerciseId || it.name.equals(room.exerciseName, ignoreCase = true)
                        } ?: availableExercises.firstOrNull()
                        if (matched != null) {
                            onLaunchLiveMatchCamera(room, matched)
                        }
                    },
                    onLeaveRoom = onLeaveRoom
                )

                // Leaderboard Filter Row (Beginner / Intermediate / Advanced + Weekly / All-Time)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Rankings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ChampionGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = weeklyOnly,
                                    onClick = { onToggleWeekly(true) },
                                    label = { Text("Weekly") }
                                )
                                FilterChip(
                                    selected = !weeklyOnly,
                                    onClick = { onToggleWeekly(false) },
                                    label = { Text("All-Time") }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "ALL" to "All Levels",
                                CalisthenicsLevel.BEGINNER.id to "Beginner",
                                CalisthenicsLevel.INTERMEDIATE.id to "Intermediate",
                                CalisthenicsLevel.ADVANCED.id to "Advanced"
                            ).forEach { (id, label) ->
                                FilterChip(
                                    selected = selectedTier == id,
                                    onClick = { onSelectTier(id) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                if (leaderboard.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(36.dp))
                            Text("No athletes ranked in this tier yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Complete a workout or Live Camera battle today to climb to #1!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    leaderboard.forEachIndexed { index, athlete ->
                        val isMe = athlete.userId == myProfile?.userId
                        val rankColor = when (index) {
                            0 -> ChampionGold
                            1 -> Color(0xFFD0D8E5)
                            2 -> Color(0xFFD98B48)
                            else -> ElectricCyan
                        }
                        val shownXp = if (weeklyOnly) athlete.weeklyXp else athlete.xp
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isMe) ElectricCyan.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isMe || athlete.adminRole) 1.5.dp else 1.dp,
                                    color = when {
                                        athlete.adminRole -> ChampionGold
                                        isMe -> ElectricCyan
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    },
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { inspectedUser = athlete }
                                .testTag("leaderboard_row_$index")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = rankColor.copy(alpha = 0.18f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "#${index + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = rankColor
                                        )
                                    }
                                }

                                AthleteAvatarBadge(
                                    photoUrl = athlete.photoUrl,
                                    avatarId = athlete.avatarId,
                                    nickname = athlete.nickname,
                                    xp = shownXp,
                                    adminRole = athlete.adminRole,
                                    sizeDp = 50.dp
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = if (isMe) "${athlete.nickname} (You)" else athlete.nickname,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (athlete.adminRole) {
                                            AdminPill()
                                        }
                                    }
                                    Text(
                                        text = "${athlete.username.ifBlank { "@athlete" }} • UID: ${athlete.shortUid}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan
                                    )
                                    Text(
                                        text = CalisthenicsLevel.fromId(athlete.level).title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(16.dp))
                                        Text("${athlete.streakDays}d", fontWeight = FontWeight.Bold, color = ChampionGold)
                                    }
                                    Text("Tap Profile", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Google Sign-In Blur Gate for Name-Only users
        if (isGuestMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xB8060A11)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .widthIn(max = 440.dp)
                        .border(1.5.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                        .testTag("arena_google_blur_gate")
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(ChampionGold.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(28.dp))
                        }
                        Text(
                            "Sign in with Google to Enter the Arena",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "You are currently in Name-Only local mode, so you cannot view or join the Global Leaderboard, Friend Search, or Live Competitions yet. Sign in with Google in Settings to sync your progress and compete!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onOpenGoogleSignInSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("arena_gate_open_settings_button")
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("GO TO SETTINGS & SIGN IN", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showAddFriends && !isGuestMode) {
        AddFriendsDialog(
            myProfile = myProfile,
            searchResults = searchResults,
            isSearching = isSearching,
            incomingRequests = incomingRequests,
            outgoingRequests = outgoingRequests,
            onSearch = onSearchFriends,
            onSendRequest = onSendFriendRequest,
            onRespondRequest = onRespondFriendRequest,
            onOpenFriendProfile = {
                showAddFriends = false
                inspectedUser = it
            },
            onDismiss = { showAddFriends = false }
        )
    }

    if (inspectedUser != null && !isGuestMode) {
        val target = inspectedUser!!
        FriendProfileDialog(
            target = target,
            myUserId = myProfile?.userId.orEmpty(),
            followers = inspectedFollowers,
            following = inspectedFollowing,
            isFollowing = target.userId in myFollowingUids,
            requestAlreadySent = outgoingRequests.any { it.toUid == target.userId },
            onLoadFollowLists = onLoadFollowLists,
            onToggleFollow = { onToggleFollow(target, target.userId in myFollowingUids) },
            onSendFriendRequest = { onSendFriendRequest(target) },
            onChallengePlayer = {
                inspectedUser = null
                onChallengePlayer(target)
            },
            onDismiss = { inspectedUser = null }
        )
    }
}

@Composable
private fun MultiplayerMatchCard(
    activeRoom: ChallengeRoomDoc?,
    quickMatchTier: CalisthenicsLevel,
    roomCodeDraft: String,
    onRoomCodeChange: (String) -> Unit,
    onSelectQuickMatchTier: (CalisthenicsLevel) -> Unit,
    onStartQuickMatch: () -> Unit,
    onCreateFriendRoom: () -> Unit,
    onJoinRoomCode: () -> Unit,
    onSwitchToAiRival: (String) -> Unit,
    onLaunchLiveMatch: (ChallengeRoomDoc) -> Unit,
    onLeaveRoom: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(Color(0xFF0A2438), Color(0xFF141B29), Color(0xFF1E180A))),
                RoundedCornerShape(22.dp)
            )
            .border(1.2.dp, ChampionGold.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.SportsKabaddi, contentDescription = null, tint = ChampionGold)
                    Text("Live Multiplayer Arena", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Surface(color = ElectricCyan.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                    Text(
                        "Camera Strictly Private",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (activeRoom == null) {
                Text(
                    "Compete live with rep-only scores (rivals never see your camera). Match by tier or challenge friends with a Room Code.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD0DCEB)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        CalisthenicsLevel.BEGINNER,
                        CalisthenicsLevel.INTERMEDIATE,
                        CalisthenicsLevel.ADVANCED
                    ).forEach { lvl ->
                        FilterChip(
                            selected = quickMatchTier == lvl,
                            onClick = { onSelectQuickMatchTier(lvl) },
                            label = { Text(lvl.title) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onStartQuickMatch,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("quick_match_button")
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Quick Match", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onCreateFriendRoom,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("create_room_code_button")
                    ) {
                        Text("Generate Code", color = ChampionGold, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = roomCodeDraft,
                        onValueChange = onRoomCodeChange,
                        label = { Text("Friend Room Code") },
                        placeholder = { Text("e.g., X7K9P2") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("room_code_input")
                    )
                    Button(
                        onClick = onJoinRoomCode,
                        enabled = roomCodeDraft.length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = Color(0xFF281900)),
                        modifier = Modifier.height(52.dp).testTag("join_room_code_button")
                    ) {
                        Text("Join", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // Active Room State
                Surface(
                    color = Color(0xFF0B1422),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "ROOM CODE: ${activeRoom.roomCode}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ChampionGold
                            )
                            Text(
                                CalisthenicsLevel.fromId(activeRoom.tier).title,
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                        }

                        if (activeRoom.status == "WAITING") {
                            Text(
                                "Waiting for player to join room ${activeRoom.roomCode}...",
                                style = MaterialTheme.typography.titleSmall,
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("waiting_for_player_text")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onSwitchToAiRival(activeRoom.roomCode) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = Color(0xFF281900)),
                                    modifier = Modifier.weight(1f).height(46.dp)
                                ) {
                                    Icon(Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Match AI Rival Now", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onLeaveRoom,
                                    modifier = Modifier.height(46.dp)
                                ) {
                                    Text("Cancel", color = Color.White)
                                }
                            }
                        } else {
                            // JOINED / ACTIVE — Bold "Joined Successfully!" + Left-to-Right Sliding Roulette Card
                            Surface(
                                color = EmeraldPulse.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "JOINED SUCCESSFULLY! ${activeRoom.hostName} vs ${activeRoom.guestName.ifBlank { "Rival" }}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPulse,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp).testTag("joined_successfully_banner")
                                )
                            }

                            SlidingExerciseRouletteCard(selectedExerciseName = activeRoom.exerciseName)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onLaunchLiveMatch(activeRoom) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28)),
                                    modifier = Modifier.weight(1.4f).height(50.dp).testTag("start_live_duel_camera_button")
                                ) {
                                    Icon(Icons.Default.Videocam, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("START LIVE MATCH", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onLeaveRoom,
                                    modifier = Modifier.weight(0.6f).height(50.dp)
                                ) {
                                    Text("Leave", color = Color.White)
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
private fun SlidingExerciseRouletteCard(selectedExerciseName: String) {
    val transition = rememberInfiniteTransition(label = "exerciseCarousel")
    val slideOffset by transition.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "slideX"
    )
    val ordered = remember(selectedExerciseName) {
        (listOf(selectedExerciseName) + ARENA_ROULETTE_EXERCISES.filterNot {
            it.equals(selectedExerciseName, ignoreCase = true)
        }).take(4)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "Randomly Selected Battle Exercise",
            style = MaterialTheme.typography.labelSmall,
            color = ChampionGold,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0E1D31))
                .border(1.dp, ChampionGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(slideOffset.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ordered.forEachIndexed { idx, exName ->
                    val isLockedTarget = idx == 0
                    Surface(
                        color = if (isLockedTarget) ElectricCyan.copy(alpha = 0.22f) else Color(0xFF17263C),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.border(
                            1.dp,
                            if (isLockedTarget) ElectricCyan else Color.Transparent,
                            RoundedCornerShape(10.dp)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isLockedTarget) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = exName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isLockedTarget) FontWeight.Bold else FontWeight.Normal,
                                color = if (isLockedTarget) ElectricCyan else Color.White.copy(alpha = 0.6f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
