package com.games.poppuzzle.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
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
 * Hierarquia: três botões do mesmo tamanho empilhados (Jogar, Desafio diário, Remover anúncios);
 * só o Jogar é cheio, rosa e "respira", os outros são escuros com borda colorida. Conquistas, nuvem e ajustes ficam em ícones na barra de cima;
 * os ajustes abrem num painel de baixo.
 *
 * Movimento (respeita "Remover animações" do Android, que zera as durações):
 * - entrada escalonada: cada bloco sobe 28dp e aparece, 70ms depois do anterior, com mola;
 * - logo flutuando devagar (2,4s) e botão Jogar "respirando" com um halo, para puxar o olho;
 * - toque com mola: tudo que é clicável encolhe para 94% e volta com um quique leve;
 * - brilho que atravessa o botão "Remover anúncios" de tempos em tempos;
 * - trocas de estado (botão de compra aparece, pagamento pendente, nuvem) animadas, sem saltos.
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
        Column(Modifier.widthIn(max = 360.dp).fillMaxWidth()) {
            PlayButton(level = level, breath = breath, onPlay = onPlay, modifier = Modifier.enter(3))
            Spacer(Modifier.height(ButtonGap))
            DailyButton(dailyDone, dailyStreak, onDaily, Modifier.enter(4))
            RemoveAdsSlot(removeAds, onRemoveAds, Modifier.enter(5))
        }

        Spacer(Modifier.weight(1f))

        BottomHint(removeAds = removeAds, modifier = Modifier.enter(6))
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

/**
 * Nuvem do Play Games na barra de cima. Desconectado (ou com erro): vira um botãozinho
 * "☁️ Salvar progresso" com ponto âmbar pulsando devagar; toque = entrar no Play Games.
 * Conectado: encolhe para o ícone redondo com ponto verde (azul piscando enquanto sincroniza).
 */
@Composable
private fun CloudIcon(state: CloudState, onSignIn: () -> Unit) {
    if (state == CloudState.Disabled) return
    val canSignIn = state == CloudState.SignedOut || state == CloudState.Error
    AnimatedContent(
        targetState = canSignIn,
        transitionSpec = {
            fadeIn(tween(250, delayMillis = 100)) togetherWith fadeOut(tween(120)) using
                SizeTransform(clip = false) { _, _ -> spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow) }
        },
        label = "cloud",
    ) { signIn ->
        if (signIn) SaveProgressChip(isError = state == CloudState.Error, onClick = onSignIn) else CloudStatusIcon(state)
    }
}

@Composable
private fun SaveProgressChip(isError: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPressScale(source)
    val glow by rememberInfiniteTransition(label = "saveChip").animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "saveDot",
    )
    val label = stringResource(if (isError) R.string.cloud_retry_short else R.string.cloud_save_short)
    val description = stringResource(if (isError) R.string.cloud_error else R.string.cloud_sign_in)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Glass,
        contentColor = Color.White,
        border = BorderStroke(1.dp, GlassBorder),
        interactionSource = source,
        modifier = Modifier
            .height(44.dp)
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .semantics { contentDescription = description },
    ) {
        Row(Modifier.padding(start = 12.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("☁️", fontSize = 17.sp)
            Spacer(Modifier.width(8.dp))
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(8.dp)
                    .graphicsLayer { alpha = glow }
                    .background(if (isError) Color(0xFFEF5350) else Amber, CircleShape),
            )
        }
    }
}

@Composable
private fun CloudStatusIcon(state: CloudState) {
    val pulse by rememberInfiniteTransition(label = "cloud").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "cloudPulse",
    )
    val syncing = state == CloudState.Syncing
    val description = stringResource(if (syncing) R.string.cloud_syncing else R.string.cloud_synced)
    Box {
        RoundIcon("☁️", description, onClick = {})
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 2.dp, end = 2.dp)
                .size(11.dp)
                .graphicsLayer { alpha = if (syncing) pulse else 1f }
                .background(if (syncing) Color(0xFF4FC3F7) else Color(0xFF66BB6A), CircleShape),
        )
    }
}

// ---------------------------------------------------------------- botão principal

@Composable
private fun PlayButton(level: Int, breath: Float, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPressScale(source)
    val shape = PillShape
    Box(modifier.fillMaxWidth().height(ButtonHeight), contentAlignment = Alignment.Center) {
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

/** Os três botões têm exatamente o mesmo tamanho; só a cor diz qual é o principal. */
private val ButtonHeight = 72.dp
private val ButtonGap = 12.dp
private val PillShape = RoundedCornerShape(36.dp)

/** Selo pequeno à direita do botão (sequência 🔥 ou preço). */
@Composable
private fun Badge(text: String, background: Color, content: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(background, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = content, maxLines = 1)
    }
}

/** Miolo dos botões secundários: ícone num círculo, título + frase curta e um selo opcional à direita. */
@Composable
private fun PillContent(
    icon: String,
    title: String,
    subtitle: String,
    subtitleColor: Color,
    modifier: Modifier = Modifier,
    badge: @Composable () -> Unit = {},
) {
    Row(
        modifier.fillMaxSize().padding(start = 14.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).background(Color.White.copy(alpha = 0.08f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text(icon, fontSize = 20.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 12.5.sp, color = subtitleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        badge()
    }
}

@Composable
private fun DailyButton(done: Boolean, streak: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPressScale(source)
    val flicker by rememberInfiniteTransition(label = "flame").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flameFlicker",
    )
    val subtitle = when {
        done -> stringResource(R.string.daily_done)
        streak > 0 -> stringResource(R.string.daily_keep)
        else -> stringResource(R.string.daily_start)
    }
    Surface(
        onClick = onClick,
        enabled = !done,
        shape = PillShape,
        color = if (done) Glass else CardDark,
        contentColor = if (done) Muted else Color.White,
        border = if (done) BorderStroke(1.dp, GlassBorder) else BorderStroke(1.5.dp, Brush.linearGradient(listOf(Amber, Color(0xFFFF8A65)))),
        interactionSource = source,
        modifier = modifier
            .fillMaxWidth()
            .height(ButtonHeight)
            .graphicsLayer {
                scaleX = press
                scaleY = press
            },
    ) {
        PillContent(
            icon = "📅",
            title = stringResource(R.string.daily_title),
            subtitle = subtitle,
            subtitleColor = if (done) Muted else Amber,
        ) {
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
    }
}

/**
 * Lugar do botão de compra: some quando não há produto à venda (não cadastrado ou já comprado).
 * Quando o preço chega da Play, o botão desce abrindo espaço (mola) e aparece por cima.
 */
@Composable
private fun RemoveAdsSlot(state: RemoveAdsState, onBuy: () -> Unit, modifier: Modifier = Modifier) {
    val showShop = state is RemoveAdsState.ForSale || state is RemoveAdsState.Pending
    AnimatedVisibility(
        visible = showShop,
        modifier = modifier,
        enter = expandVertically(
            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
            expandFrom = Alignment.Top,
        ) + fadeIn(tween(durationMillis = 300, delayMillis = 120)),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(tween(150)),
        label = "shopButton",
    ) {
        Column {
            Spacer(Modifier.height(ButtonGap))
            RemoveAdsButton(state, onBuy)
        }
    }
}

@Composable
private fun RemoveAdsButton(state: RemoveAdsState, onBuy: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPressScale(source)
    // Brilho atravessa o botão em ~1/4 do ciclo; no resto do tempo fica fora da área (pausa natural).
    val sweep by rememberInfiniteTransition(label = "shine").animateFloat(
        initialValue = -1f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "shineSweep",
    )
    Surface(
        onClick = onBuy,
        enabled = state is RemoveAdsState.ForSale,
        shape = PillShape,
        color = CardDark,
        contentColor = Color.White,
        border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(Gold, Pop))),
        interactionSource = source,
        modifier = Modifier
            .fillMaxWidth()
            .height(ButtonHeight)
            .graphicsLayer {
                scaleX = press
                scaleY = press
            },
    ) {
        PillContent(
            icon = "🚫",
            title = stringResource(R.string.remove_ads_title),
            subtitle = if (state == RemoveAdsState.Pending) {
                stringResource(R.string.remove_ads_pending)
            } else {
                stringResource(R.string.remove_ads_hint)
            },
            subtitleColor = Gold,
            modifier = Modifier.drawWithContent {
                drawContent()
                val x = sweep * size.width
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent),
                        start = Offset(x - size.width * 0.25f, 0f),
                        end = Offset(x + size.width * 0.25f, size.height),
                    ),
                )
            },
        ) {
            AnimatedContent(
                targetState = state,
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
                label = "shopState",
            ) { s ->
                if (s is RemoveAdsState.ForSale) Badge(s.price, Gold, AmberInk) else Badge("⏳", Glass, Color.White)
            }
        }
    }
}

// ---------------------------------------------------------------- rodapé e ajustes

/** Rodapé discreto: só o selo de compra feita (o convite do Play Games foi para a barra de cima). */
@Composable
private fun BottomHint(removeAds: RemoveAdsState, modifier: Modifier = Modifier) {
    Box(modifier.height(40.dp), contentAlignment = Alignment.Center) {
        if (removeAds == RemoveAdsState.Owned) {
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
