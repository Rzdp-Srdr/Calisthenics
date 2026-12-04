package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.CalisthenicsLevel
import com.example.data.remote.FollowDoc
import com.example.data.remote.FriendRequestDoc
import com.example.data.remote.PublicProfileDoc
import com.example.data.remote.UserProfileDoc
import com.example.ui.components.AthleteAvatarBadge
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse

@Composable
fun AddFriendsDialog(
    myProfile: UserProfileDoc?,
    searchResults: List<PublicProfileDoc>,
    isSearching: Boolean,
    incomingRequests: List<FriendRequestDoc>,
    outgoingRequests: List<FriendRequestDoc>,
    onSearch: (String) -> Unit,
    onSendRequest: (PublicProfileDoc) -> Unit,
    onRespondRequest: (FriendRequestDoc, Boolean) -> Unit,
    onOpenFriendProfile: (PublicProfileDoc) -> Unit,
    onDismiss: () -> Unit
) {
    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Search Friend, 1 = Friend Requests
    var query by remember { mutableStateOf("") }
    val pendingIncoming = incomingRequests.filter { it.status == "PENDING" }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 650.dp)
                .border(1.5.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                .testTag("add_friends_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Rounded-rectangle top UID + Username card ending with OK button
                Surface(
                    color = ElectricCyan.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "YOUR FRIEND ID",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampionGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "UID: ${myProfile?.shortUid?.ifBlank { "Generating" } ?: "N/A"}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ElectricCyan
                            )
                            val uname = myProfile?.username.orEmpty()
                            if (uname.isNotBlank()) {
                                Text(
                                    text = "Username: $uname",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = Color(0xFF001E28)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(44.dp).testTag("add_friends_ok_button")
                        ) {
                            Text("OK", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Sliding Toggle: Search Friend <-> Friend Requests
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val searchBg by animateColorAsState(
                            if (activeSubTab == 0) ElectricCyan else Color.Transparent,
                            label = "searchTabBg"
                        )
                        val reqBg by animateColorAsState(
                            if (activeSubTab == 1) ChampionGold else Color.Transparent,
                            label = "reqTabBg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(searchBg)
                                .clickable { activeSubTab = 0 }
                                .testTag("toggle_search_friend"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Search Friend",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (activeSubTab == 0) Color(0xFF001E28) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(reqBg)
                                .clickable { activeSubTab = 1 }
                                .testTag("toggle_friend_requests"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (pendingIncoming.isNotEmpty()) {
                                    "Requests (${pendingIncoming.size})"
                                } else {
                                    "Friend Requests"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (activeSubTab == 1) Color(0xFF281900) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = activeSubTab,
                    transitionSpec = {
                        if (targetState > initialState) {
                            slideInHorizontally(tween(240)) { it / 2 } togetherWith slideOutHorizontally(tween(240)) { -it / 2 }
                        } else {
                            slideInHorizontally(tween(240)) { -it / 2 } togetherWith slideOutHorizontally(tween(240)) { it / 2 }
                        }
                    },
                    label = "friendTabContent"
                ) { tab ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (tab == 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    label = { Text("Global UID or @username") },
                                    placeholder = { Text("e.g., RAJ02347 or @raj") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("friend_search_input")
                                )
                                Button(
                                    onClick = { onSearch(query) },
                                    enabled = query.isNotBlank() && !isSearching,
                                    modifier = Modifier.height(54.dp).testTag("friend_search_submit")
                                ) {
                                    if (isSearching) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.Search, contentDescription = "Search")
                                    }
                                }
                            }

                            if (searchResults.isEmpty() && !isSearching) {
                                Text(
                                    "Search globally by exact UID, @username, or athlete name to add friends or challenge them.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                searchResults.forEach { user ->
                                    val alreadySent = outgoingRequests.any { it.toUid == user.userId }
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenFriendProfile(user) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            AthleteAvatarBadge(
                                                photoUrl = user.photoUrl,
                                                avatarId = user.avatarId,
                                                nickname = user.nickname,
                                                xp = user.xp,
                                                adminRole = user.adminRole,
                                                sizeDp = 46.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(user.nickname, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    if (user.adminRole) {
                                                        AdminPill()
                                                    }
                                                }
                                                Text(
                                                    "${user.username.ifBlank { "@athlete" }} • UID: ${user.shortUid}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ElectricCyan
                                                )
                                            }
                                            if (user.userId != myProfile?.userId) {
                                                OutlinedButton(
                                                    onClick = { onSendRequest(user) },
                                                    enabled = !alreadySent,
                                                    modifier = Modifier.height(44.dp)
                                                ) {
                                                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (alreadySent) "Sent" else "Add")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Friend Requests + Activity Summary Chart
                            val acceptedCount = incomingRequests.count { it.status == "ACCEPTED" } +
                                outgoingRequests.count { it.status == "ACCEPTED" }
                            Surface(
                                color = ChampionGold.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    RequestMetric("Incoming", "${pendingIncoming.size}", ElectricCyan)
                                    RequestMetric("Sent", "${outgoingRequests.size}", ChampionGold)
                                    RequestMetric("Friends", "$acceptedCount", EmeraldPulse)
                                }
                            }

                            if (pendingIncoming.isEmpty()) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        "No pending friend requests right now. New requests will also notify you automatically!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                pendingIncoming.forEach { req ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(req.fromName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "${req.fromUsername} • UID: ${req.fromShortUid}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ElectricCyan
                                                )
                                                if (req.note.isNotBlank()) {
                                                    Text(req.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Button(
                                                    onClick = { onRespondRequest(req, true) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = Color(0xFF002614)),
                                                    modifier = Modifier.height(42.dp)
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = "Accept", modifier = Modifier.size(16.dp))
                                                }
                                                OutlinedButton(
                                                    onClick = { onRespondRequest(req, false) },
                                                    modifier = Modifier.height(42.dp)
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = "Decline", tint = CoralAlert, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (outgoingRequests.isNotEmpty()) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Text("Outgoing Requests", style = MaterialTheme.typography.labelLarge, color = ChampionGold)
                                outgoingRequests.take(10).forEach { req ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${req.toName} (${req.toUsername})", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            req.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (req.status == "ACCEPTED") EmeraldPulse else ChampionGold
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FriendProfileDialog(
    target: PublicProfileDoc,
    myUserId: String,
    followers: List<FollowDoc>,
    following: List<FollowDoc>,
    isFollowing: Boolean,
    requestAlreadySent: Boolean,
    onLoadFollowLists: (String) -> Unit,
    onToggleFollow: () -> Unit,
    onSendFriendRequest: () -> Unit,
    onChallengePlayer: () -> Unit,
    onDismiss: () -> Unit
) {
    LaunchedEffect(target.userId) {
        onLoadFollowLists(target.userId)
    }

    var followTab by remember { mutableIntStateOf(0) } // 0 = Unlocked Skills, 1 = Followers, 2 = Following
    val unlocked = remember(target.unlockedSkillsCsv) {
        target.unlockedSkillsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp)
                .border(1.5.dp, if (target.adminRole) ChampionGold else ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                .testTag("friend_profile_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AthleteAvatarBadge(
                        photoUrl = target.photoUrl,
                        avatarId = target.avatarId,
                        nickname = target.nickname,
                        xp = target.xp,
                        adminRole = target.adminRole,
                        sizeDp = 64.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(target.nickname, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            if (target.adminRole) AdminPill()
                        }
                        Text(
                            "${target.username.ifBlank { "@athlete" }} • UID: ${target.shortUid}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                CalisthenicsLevel.fromId(target.level).title,
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampionGold
                            )
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(14.dp))
                            Text("${target.streakDays}d streak", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Socials if provided
                if (target.instagramHandle.isNotBlank() || target.facebookHandle.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (target.instagramHandle.isNotBlank()) {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(50)) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AlternateEmail, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("IG: ${target.instagramHandle}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (target.facebookHandle.isNotBlank()) {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(50)) {
                                Text("FB: ${target.facebookHandle}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }

                // Followers / Following / Unlocked Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileTabChip(
                        label = "Unlocked (${unlocked.size})",
                        selected = followTab == 0,
                        onClick = { followTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    ProfileTabChip(
                        label = "Followers (${followers.size})",
                        selected = followTab == 1,
                        onClick = { followTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                    ProfileTabChip(
                        label = "Following (${following.size})",
                        selected = followTab == 2,
                        onClick = { followTab = 2 },
                        modifier = Modifier.weight(1f)
                    )
                }

                when (followTab) {
                    0 -> {
                        if (unlocked.isEmpty()) {
                            Text("No skill milestones unlocked yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                unlocked.forEach { skill ->
                                    Surface(
                                        color = EmeraldPulse.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.border(1.dp, EmeraldPulse.copy(alpha = 0.45f), RoundedCornerShape(50))
                                    ) {
                                        Text(skill, style = MaterialTheme.typography.labelMedium, color = EmeraldPulse, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (followers.isEmpty()) {
                            Text("No followers yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            followers.forEach { f ->
                                Text("• ${f.followerName} (${f.followerUsername.ifBlank { f.followerUid.take(8) }})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    else -> {
                        if (following.isEmpty()) {
                            Text("Not following anyone yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            following.forEach { f ->
                                Text("• ${f.targetName} (${f.targetUsername.ifBlank { f.targetUid.take(8) }})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                if (target.userId != myUserId) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onToggleFollow,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(if (isFollowing) "Following" else "Follow")
                        }
                        OutlinedButton(
                            onClick = onSendFriendRequest,
                            enabled = !requestAlreadySent,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(if (requestAlreadySent) "Requested" else "Add Friend")
                        }
                    }

                    Button(
                        onClick = onChallengePlayer,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("challenge_friend_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = Color(0xFF281900))
                    ) {
                        Icon(Icons.Default.SportsKabaddi, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("CHALLENGE TO LIVE MATCH", fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
fun AdminPill() {
    Surface(
        color = ChampionGold.copy(alpha = 0.2f),
        shape = RoundedCornerShape(50),
        modifier = Modifier.border(1.dp, ChampionGold, RoundedCornerShape(50))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(Icons.Default.Verified, contentDescription = "Admin", tint = ChampionGold, modifier = Modifier.size(12.dp))
            Text("ADMIN", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ChampionGold)
        }
    }
}

@Composable
private fun RequestMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) ElectricCyan.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .height(42.dp)
            .border(
                1.dp,
                if (selected) ElectricCyan else Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
