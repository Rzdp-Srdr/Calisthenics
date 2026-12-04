package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ElectricCyan

fun openInstagramProfile(context: Context) {
    val profileUrl = "https://www.instagram.com/onlybout.raj/"
    val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("http://instagram.com/_u/onlybout.raj")).apply {
        setPackage("com.instagram.android")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(appIntent)
    } catch (_: ActivityNotFoundException) {
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(profileUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(browserIntent)
        } catch (_: Exception) {
        }
    }
}

@Composable
fun InstagramVectorLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(22.dp)) {
        val grad = Brush.linearGradient(
            colors = listOf(Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF8134AF), Color(0xFF515BD4))
        )
        drawRoundRect(
            brush = grad,
            topLeft = Offset(0f, 0f),
            size = size,
            cornerRadius = CornerRadius(size.width * 0.28f, size.width * 0.28f)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(size.width * 0.18f, size.height * 0.18f),
            size = Size(size.width * 0.64f, size.height * 0.64f),
            cornerRadius = CornerRadius(size.width * 0.18f, size.width * 0.18f),
            style = Stroke(width = 2.6f)
        )
        drawCircle(
            color = Color.White,
            radius = size.width * 0.15f,
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            style = Stroke(width = 2.5f)
        )
        drawCircle(
            color = Color.White,
            radius = size.width * 0.045f,
            center = Offset(size.width * 0.70f, size.height * 0.30f)
        )
    }
}

@Composable
fun DeveloperCreditsCard(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .clickable { openInstagramProfile(context) }
            .padding(if (compact) 12.dp else 16.dp)
            .testTag("developer_credits_card"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "DEVELOPED BY RAJ",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = ChampionGold
        )
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            InstagramVectorLogo()
            Spacer(Modifier.width(8.dp))
            Text(
                text = "ONLYBOUT.RAJ",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ElectricCyan
            )
        }
        if (!compact) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Tap to open Instagram profile",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
