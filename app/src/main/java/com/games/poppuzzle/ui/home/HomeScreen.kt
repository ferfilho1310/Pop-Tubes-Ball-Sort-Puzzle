package com.games.poppuzzle.ui.home

import androidx.compose.foundation.Image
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.games.poppuzzle.R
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
    /** Botão "Opções de privacidade": só aparece quando a lei do país do jogador exige (UMP). */
    onPrivacyOptions: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.logo_mark),
            contentDescription = null, // o título logo abaixo já diz o nome do jogo
            modifier = Modifier.size(width = 150.dp, height = 168.dp),
        )
        Spacer(Modifier.height(16.dp))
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
        if (onPrivacyOptions != null) {
            TextButton(onClick = onPrivacyOptions) {
                Text(stringResource(R.string.privacy_options), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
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
