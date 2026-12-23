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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.games.poppuzzle.R
import com.games.poppuzzle.billing.RemoveAdsState
import com.games.poppuzzle.cloud.CloudState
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
    removeAds: RemoveAdsState = RemoveAdsState.Unavailable,
    onRemoveAds: () -> Unit = {},
    cloud: CloudState = CloudState.Disabled,
    onCloudSignIn: () -> Unit = {},
    dailyDone: Boolean = false,
    dailyStreak: Int = 0,
    onDaily: () -> Unit = {},
    onAchievements: (() -> Unit)? = null,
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
        Spacer(Modifier.height(16.dp))
        DailyButton(dailyDone, dailyStreak, onDaily)
        Spacer(Modifier.height(12.dp))
        RemoveAdsRow(removeAds, onRemoveAds)
        CloudRow(cloud, onCloudSignIn)
        if (onAchievements != null) {
            TextButton(onClick = onAchievements) {
                Text(stringResource(R.string.achievements_button), color = Color.White)
            }
        }
        Spacer(Modifier.height(28.dp))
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

/** Compra "remover anúncios": botão com o preço da Play, ou o selo de já comprado. */
@Composable
private fun RemoveAdsRow(state: RemoveAdsState, onBuy: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    when (state) {
        is RemoveAdsState.ForSale -> OutlinedButton(onClick = onBuy, shape = RoundedCornerShape(24.dp)) {
            Text(stringResource(R.string.remove_ads_buy, state.price), color = Color.White)
        }
        RemoveAdsState.Pending -> Text(stringResource(R.string.remove_ads_pending), color = muted, fontSize = 14.sp)
        RemoveAdsState.Owned -> Text(stringResource(R.string.remove_ads_owned), color = muted, fontSize = 14.sp)
        RemoveAdsState.Unavailable -> Unit
    }
}

/** Situação do salvamento no Play Games. */
@Composable
private fun CloudRow(state: CloudState, onSignIn: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    when (state) {
        CloudState.Disabled -> Unit
        CloudState.SignedOut -> TextButton(onClick = onSignIn) {
            Text(stringResource(R.string.cloud_sign_in), color = muted, fontSize = 14.sp, textAlign = TextAlign.Center)
        }
        CloudState.Error -> TextButton(onClick = onSignIn) {
            Text(stringResource(R.string.cloud_error), color = muted, fontSize = 14.sp, textAlign = TextAlign.Center)
        }
        CloudState.Syncing -> Text(stringResource(R.string.cloud_syncing), color = muted, fontSize = 14.sp)
        CloudState.Synced -> Text(stringResource(R.string.cloud_synced), color = muted, fontSize = 14.sp)
    }
}

/** Desafio diário: botão com a sequência atual, ou aviso de que já foi feito hoje. */
@Composable
private fun DailyButton(done: Boolean, streak: Int, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !done,
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB74D), contentColor = Color(0xFF3A2400)),
        modifier = Modifier.widthIn(min = 240.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.daily_button), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            when {
                done -> Text(stringResource(R.string.daily_done), fontSize = 13.sp)
                streak > 0 -> Text(stringResource(R.string.daily_streak, streak), fontSize = 13.sp)
            }
        }
    }
}
