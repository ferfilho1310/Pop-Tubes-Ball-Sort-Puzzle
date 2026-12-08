package com.games.poppuzzle.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.games.poppuzzle.R
import com.games.poppuzzle.ui.theme.BallColors
import com.games.poppuzzle.ui.theme.Pop

@Composable
fun HomeScreen(
    level: Int,
    colorBlind: Boolean,
    haptics: Boolean,
    music: Boolean,
    onPlay: () -> Unit,
    onColorBlindChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onMusicChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        DecorativeBalls()
        Spacer(Modifier.height(24.dp))
        Text("Pop Tubes", fontSize = 48.sp, fontWeight = FontWeight.Black, color = Color.White)
        Text(
            "Ball Sort Puzzle",
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(48.dp))
        Button(
            onClick = onPlay,
            shape = RoundedCornerShape(32.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Pop),
            modifier = Modifier.widthIn(min = 240.dp).height(64.dp),
        ) {
            Text(
                stringResource(R.string.play_level, level),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(48.dp))
        SettingRow(stringResource(R.string.setting_color_blind), colorBlind, onColorBlindChange)
        SettingRow(stringResource(R.string.setting_music), music, onMusicChange)
        SettingRow(stringResource(R.string.setting_haptics), haptics, onHapticsChange)
    }
}

@Composable
private fun SettingRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.widthIn(max = 320.dp).fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun DecorativeBalls() {
    Canvas(Modifier.size(width = 220.dp, height = 44.dp)) {
        val count = 5
        val gap = size.width / count
        val radius = minOf(gap * 0.4f, size.height / 2f)
        for (i in 0 until count) {
            val color = BallColors[i]
            val center = Offset(gap * (i + 0.5f), size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(lerp(color, Color.White, 0.45f), color, lerp(color, Color.Black, 0.35f)),
                    center = center + Offset(-radius * 0.35f, -radius * 0.35f),
                    radius = radius * 1.6f,
                ),
                radius = radius,
                center = center,
            )
        }
    }
}
