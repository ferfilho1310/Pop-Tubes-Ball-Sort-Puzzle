package com.games.poppuzzle.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.util.Log
import com.games.poppuzzle.R

/**
 * Música ambiente em loop, com volume baixo.
 *
 * - Toca só com o app visível: a Activity chama [onAppVisible] e [onAppHidden].
 * - Respeita a opção "Música" ([setEnabled]).
 * - Usa o fluxo de mídia, então o botão de volume do celular controla a música
 *   e o modo silencioso do sistema não é ignorado.
 */
class MusicPlayer(context: Context) {

    private val appContext = context.applicationContext
    private var player: MediaPlayer? = null
    private var enabled = true
    private var visible = false

    fun setEnabled(value: Boolean) {
        enabled = value
        update()
    }

    fun onAppVisible() {
        visible = true
        update()
    }

    fun onAppHidden() {
        visible = false
        update()
    }

    fun release() {
        player?.release()
        player = null
    }

    private fun update() {
        if (enabled && visible) start() else pause()
    }

    private fun start() {
        val p = player ?: create() ?: return
        if (!p.isPlaying) p.start()
    }

    private fun pause() {
        player?.let { if (it.isPlaying) it.pause() }
    }

    private fun create(): MediaPlayer? = try {
        MediaPlayer.create(
            appContext,
            R.raw.ambient_loop,
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build(),
            AudioManager.AUDIO_SESSION_ID_GENERATE,
        )?.apply {
            isLooping = true
            setVolume(VOLUME, VOLUME)
        }.also { player = it }
    } catch (e: Exception) {
        // Sem música não é motivo para o jogo parar.
        Log.w("MusicPlayer", "Não foi possível iniciar a música", e)
        null
    }

    private companion object {
        /** Volume relativo ao volume de mídia do aparelho: baixo, só de fundo. */
        const val VOLUME = 0.25f
    }
}
