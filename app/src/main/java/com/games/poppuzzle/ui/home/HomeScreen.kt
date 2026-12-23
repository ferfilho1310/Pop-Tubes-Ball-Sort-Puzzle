package com.games.poppuzzle.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.games.poppuzzle.R
import com.games.poppuzzle.billing.RemoveAdsState
import com.games.poppuzzle.cloud.CloudState
import com.games.poppuzzle.ui.theme.Pop
import kotlinx.coroutines.delay

private val Muted = Color(0xFFD9CCF5)
private val Glass = Color.White.copy(alpha = 0.08f)
private val GlassBorder = Color.White.copy(alpha = 0.14f)
private val Amber = Color(0xFFFFB74D)
private val AmberInk = Color(0xFF3A2400)
private val Gold = Color(0xFFFFD54F)
private val CardDark = Color(0xFF2E1D5C)

/**
 * Tela inicial.
 *
 * Hierarquia: um único botão principal (Jogar); logo abaixo, dois cartões do mesmo tamanho
 * (Desafio diário e Remover anúncios). Conquistas, nuvem e ajustes ficam em ícones na barra de cima;
 * os ajustes abrem num painel de baixo.
 *
 * Movimento (respeita "Remover animações" do Android, que zera as durações):
 * - entrada escalonada: cada bloco sobe 28dp e aparece, 70ms depois do anterior, com mola;
 * - logo flutuando devagar (2,4s) e botão Jogar "respirando" com um halo, para puxar o olho;
 * - toque com mola: tudo que é clicável encolhe para 94% e volta com um quique leve;
 * - brilho que atravessa o cartão "Remover anúncios" de tempos em tempos;
 * - trocas de estado (cartão de compra aparece, pagamento pendente, nuvem) animadas, sem saltos.
 */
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
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val loop = rememberInfiniteTransition(label = "home")
    val float by loop.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logoFloat",
    )
    val breath by loop.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "playBreath",
    )

    Column(
        modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopBar(
            cloud = cloud,
            onCloudSignIn = onCloudSignIn,
            onAchievements = onAchievements,
            onSettings = { showSettings = true },
            modifier = Modifier.enter(0),
        )

        Spacer(Modifier.weight(1f))

        Image(
            painter = painterResource(R.drawable.logo_mark),
            contentDescription = null, // o título logo abaixo já diz o nome do jogo
            modifier = Modifier
                .enter(1)
                .size(width = 128.dp, height = 144.dp)
                .graphicsLayer {
                    translationY = float * 6.dp.toPx()
                    rotationZ = float * 1.5f
                },
        )
        Spacer(Modifier.height(10.dp))
        Column(Modifier.enter(2), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Pop Tubes", fontSize = 44.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text("Ball Sort Puzzle", fontSize = 17.sp, color = Muted)
        }

        Spacer(Modifier.height(32.dp))
        PlayButton(level = level, breath = breath, onPlay = onPlay, modifier = Modifier.enter(3))

        Spacer(Modifier.height(14.dp))
        CardsRow(
            dailyDone = dailyDone,
            dailyStreak = dailyStreak,
            onDaily = onDaily,
            removeAds = removeAds,
            onRemoveAds = onRemoveAds,
            modifier = Modifier.enter(4),
        )

        Spacer(Modifier.weight(1f))

        BottomHint(cloud = cloud, removeAds = removeAds, onCloudSignIn = onCloudSignIn, modifier = Modifier.enter(5))
    }

    if (showSettings) {
        SettingsSheet(
            onDismiss = { showSettings = false },
            colorBlind = colorBlind,
            music = music,
            haptics = haptics,
            onColorBlindChange = onColorBlindChange,
            onMusicChange = onMusicChange,
            onHapticsChange = onHapticsChange,
            onPrivacyOptions = onPrivacyOptions,
        )
    }
}

// ---------------------------------------------------------------- barra de cima

@Composable
private fun TopBar(
    cloud: CloudState,
    onCloudSignIn: () -> Unit,
    onAchievements: (() -> Unit)?,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AnimatedContent(
            targetState = onAchievements != null,
            transitionSpec = { (fadeIn(tween(250)) + scaleIn(initialScale = 0.6f)) togetherWith fadeOut(tween(150)) },
            label = "achievements",
        ) { visible ->
            if (visible && onAchievements != null) {
                RoundIcon("🏆", stringResource(R.string.achievements_button), onAchievements)
            } else {
                Spacer(Modifier.size(44.dp)) // guarda o lugar: nada pula quando o ícone aparece
            }
        }
        Spacer(Modifier.weight(1f))
        CloudIcon(cloud, onCloudSignIn)
        Spacer(Modifier.width(10.dp))
        RoundIcon("⚙️", stringResource(R.string.settings_title), onSettings)
    }
}

@Composable
private fun RoundIcon(emoji: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPressScale(source)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Glass,
        border = BorderStroke(1.dp, GlassBorder),
        interactionSource = source,
        modifier = modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .semantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) { Text(emoji, fontSize = 19.sp) }
    }
}

/** Nuvem do Play Games: ponto verde = salvo; âmbar = toque para entrar; piscando = sincronizando. */
@Composable
private fun CloudIcon(state: CloudState, onSignIn: () -> Unit) {
    if (state == CloudState.Disabled) return
    val pulse by rememberInfiniteTransition(label = "cloud").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "cloudPulse",
    )
    val (dot, description) = when (state) {
        CloudState.Synced -> Color(0xFF66BB6A) to stringResource(R.string.cloud_synced)
        CloudState.Syncing -> Color(0xFF4FC3F7) to stringResource(R.string.cloud_syncing)
        CloudState.Error -> Color(0xFFEF5350) to stringResource(R.string.cloud_error)
        else -> Amber to stringResource(R.string.cloud_sign_in)
    }
    val canSignIn = state == CloudState.SignedOut || state == CloudState.Error
    Box {
        RoundIcon("☁️", description, onClick = { if (canSignIn) onSignIn() })
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 2.dp, end = 2.dp)
                .size(11.dp)
                .graphicsLayer { alpha = if (state == CloudState.Syncing) pulse else 1f }
                .background(dot, CircleShape),
        )
    }
}

// ---------------------------------------------------------------- botão principal

@Composable
private fun PlayButton(level: Int, breath: Float, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPressScale(source)
    val shape = RoundedCornerShape(38.dp)
    Box(modifier.widthIn(max = 360.dp).fillMaxWidth().height(76.dp), contentAlignment = Alignment.Center) {
        // Halo que "respira" atrás do botão.
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = 1f + breath * 0.05f
                    scaleY = 1f + breath * 0.22f
                    alpha = 0.45f * (1f - breath) + 0.08f
                }
                .background(Pop, shape),
        )
        Surface(
            onClick = onPlay,
            shape = shape,
            color = Pop,
            contentColor = Color.White,
            shadowElevation = 10.dp,
            interactionSource = source,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = press * (1f + breath * 0.015f)
                    scaleX = s
                    scaleY = s
                },
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayTriangle()
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(stringResource(R.string.play_label), fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text(
                        stringResource(R.string.level_title, level),
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

/** Triângulo de "play" desenhado (o caractere ▶ vira emoji em muitos aparelhos). */
@Composable
private fun PlayTriangle() {
    Canvas(Modifier.size(width = 18.dp, height = 20.dp)) {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, size.height / 2f)
            lineTo(0f, size.height)
            close()
        }
        drawPath(path, Color.White)
    }
}

// ---------------------------------------------------------------- cartões

private val CardHeight = 96.dp
private val CardGap = 12.dp
private val CardShape = RoundedCornerShape(22.dp)

/**
 * Desafio diário e Remover anúncios: sempre do mesmo tamanho (metade da linha) e com o mesmo peso visual,
 * para o Jogar continuar sendo o único destaque. Sem produto à venda, o Desafio fica sozinho e centralizado;
 * quando o produto aparece, o cartão de compra abre da esquerda e o Desafio desliza para o lado.
 */
@Composable
private fun CardsRow(
    dailyDone: Boolean,
    dailyStreak: Int,
    onDaily: () -> Unit,
    removeAds: RemoveAdsState,
    onRemoveAds: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showShop = removeAds is RemoveAdsState.ForSale || removeAds is RemoveAdsState.Pending
    BoxWithConstraints(modifier.widthIn(max = 360.dp).fillMaxWidth()) {
        val cardWidth = (maxWidth - CardGap) / 2
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DailyCard(dailyDone, dailyStreak, onDaily, Modifier.width(cardWidth).height(CardHeight))
            AnimatedVisibility(
                visible = showShop,
                enter = expandHorizontally(
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                    expandFrom = Alignment.Start,
                ) + fadeIn(tween(durationMillis = 300, delayMillis = 120)),
                exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut(tween(150)),
                label = "shopCard",
            ) {
                Row {
                    Spacer(Modifier.width(CardGap))
                    RemoveAdsCard(removeAds, onRemoveAds, Modifier.width(cardWidth).height(CardHeight))
                }
            }
        }
    }
}

/** Selo pequeno no canto de cima do cartão (sequência 🔥 ou preço). */
@Composable
private fun Badge(text: String, background: Color, content: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(background, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = content, maxLines = 1)
    }
}

@Composable
private fun DailyCard(done: Boolean, streak: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPressScale(source)
    val flicker by rememberInfiniteTransition(label = "flame").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flameFlicker",
    )
    val subtitle = when {
        done -> stringResource(R.string.daily_done_short)
        streak > 0 -> stringResource(R.string.daily_keep)
        else -> stringResource(R.string.daily_start)
    }
    Surface(
        onClick = onClick,
        enabled = !done,
        shape = CardShape,
        color = if (done) Glass else CardDark,
        contentColor = if (done) Muted else Color.White,
        border = if (done) BorderStroke(1.dp, GlassBorder) else BorderStroke(1.5.dp, Brush.linearGradient(listOf(Amber, Color(0xFFFF8A65)))),
        interactionSource = source,
        modifier = modifier.graphicsLayer {
            scaleX = press
            scaleY = press
        },
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("📅", fontSize = 20.sp)
                Spacer(Modifier.weight(1f))
                if (streak > 0 && !done) {
                    Badge(
                        text = "🔥 $streak",
                        background = Amber,
                        content = AmberInk,
                        modifier = Modifier.graphicsLayer {
                            val s = 1f + flicker * 0.06f
                            scaleX = s
                            scaleY = s
                        },
                    )
                }
            }
            Column {
                Text(stringResource(R.string.daily_title), fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 12.sp, color = if (done) Muted else Amber, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun RemoveAdsCard(state: RemoveAdsState, onBuy: () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPressScale(source)
    // Brilho atravessa o cartão em ~1/4 do ciclo; no resto do tempo fica fora da área (pausa natural).
    val sweep by rememberInfiniteTransition(label = "shine").animateFloat(
        initialValue = -1f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "shineSweep",
    )
    Surface(
        onClick = onBuy,
        enabled = state is RemoveAdsState.ForSale,
        shape = CardShape,
        color = CardDark,
        contentColor = Color.White,
        border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(Gold, Pop))),
        interactionSource = source,
        modifier = modifier.graphicsLayer {
            scaleX = press
            scaleY = press
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    val x = sweep * size.width
                    drawRect(
                        Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
                            start = Offset(x - size.width * 0.35f, 0f),
                            end = Offset(x + size.width * 0.35f, size.height),
                        ),
                    )
                }
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("🚫", fontSize = 18.sp)
                Spacer(Modifier.weight(1f))
                AnimatedContent(
                    targetState = state,
                    transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
                    label = "shopState",
                ) { s ->
                    if (s is RemoveAdsState.ForSale) Badge(s.price, Gold, AmberInk) else Badge("⏳", Glass, Color.White)
                }
            }
            Column {
                Text(stringResource(R.string.remove_ads_title), fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (state == RemoveAdsState.Pending) stringResource(R.string.remove_ads_pending_short) else stringResource(R.string.remove_ads_hint),
                    fontSize = 12.sp,
                    color = Gold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- rodapé e ajustes

@Composable
private fun BottomHint(
    cloud: CloudState,
    removeAds: RemoveAdsState,
    onCloudSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.height(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            cloud == CloudState.SignedOut -> TextButton(onClick = onCloudSignIn) {
                Text(stringResource(R.string.cloud_sign_in), color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
            removeAds == RemoveAdsState.Owned ->
                Text(stringResource(R.string.remove_ads_owned), color = Muted, fontSize = 13.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheet(
    onDismiss: () -> Unit,
    colorBlind: Boolean,
    music: Boolean,
    haptics: Boolean,
    onColorBlindChange: (Boolean) -> Unit,
    onMusicChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onPrivacyOptions: (() -> Unit)?,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF231447),
        contentColor = Color.White,
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp)) {
            Text(stringResource(R.string.settings_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            SettingRow(stringResource(R.string.setting_music), music, onMusicChange)
            SettingRow(stringResource(R.string.setting_haptics), haptics, onHapticsChange)
            SettingRow(stringResource(R.string.setting_color_blind), colorBlind, onColorBlindChange)
            if (onPrivacyOptions != null) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = GlassBorder)
                TextButton(onClick = onPrivacyOptions) {
                    Text(stringResource(R.string.privacy_options), color = Muted)
                }
            }
        }
    }
}

@Composable
private fun SettingRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), color = Muted, fontSize = 16.sp)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Pop, checkedThumbColor = Color.White),
        )
    }
}

// ---------------------------------------------------------------- movimento

/** Encolhe para 94% enquanto o dedo está em cima e volta com um quique (mola pouco amortecida). */
@Composable
private fun rememberPressScale(source: MutableInteractionSource): Float {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    return scale
}

/**
 * Entrada escalonada: o bloco [index] aparece e sobe 28dp, 70ms depois do anterior.
 * No preview do Android Studio (sem animação) já começa visível.
 */
@Composable
private fun Modifier.enter(index: Int): Modifier {
    val inPreview = LocalInspectionMode.current
    val progress = remember { Animatable(if (inPreview) 1f else 0f) }
    LaunchedEffect(Unit) {
        delay(index * 70L)
        progress.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow))
    }
    return this.graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * 28.dp.toPx()
    }
}
