package com.games.poppuzzle.observability

import com.games.poppuzzle.analytics.AnalyticsLogger

/**
 * Relatórios de falha (Crashlytics) atrás de uma interface, como os anúncios: o código do jogo
 * continua testável e os previews usam [NoCrashReporter].
 */
interface CrashReporter {
    fun setKey(key: String, value: String)
    fun log(message: String)
    fun record(error: Throwable)
}

object NoCrashReporter : CrashReporter {
    override fun setKey(key: String, value: String) = Unit
    override fun log(message: String) = Unit
    override fun record(error: Throwable) = Unit
}

/**
 * Trilha de diagnóstico acessível de qualquer lugar (anúncios, consentimento, carregamento de dados).
 * Instalado uma vez no Application por [FirebaseObservability.install].
 */
object Diagnostics {
    @Volatile
    var reporter: CrashReporter = NoCrashReporter

    fun log(message: String) = reporter.log(message)
    fun record(error: Throwable) = reporter.record(error)
    fun setKey(key: String, value: Any) = reporter.setKey(key, value.toString())
}

/**
 * Repassa cada evento de análise e deixa uma trilha no Crashlytics, para o relatório de falha mostrar
 * o que o jogador fazia. Parâmetros "level", "room" e "chapter" viram chaves personalizadas.
 */
class BreadcrumbAnalytics(
    private val delegate: AnalyticsLogger,
    private val crash: CrashReporter,
) : AnalyticsLogger {
    override fun log(event: String, params: Map<String, Any>) {
        delegate.log(event, params)
        crash.log(if (params.isEmpty()) event else "$event $params")
        for (key in KEY_PARAMS) params[key]?.let { crash.setKey(key, it.toString()) }
    }

    override fun setUserProperty(name: String, value: String) {
        delegate.setUserProperty(name, value)
        crash.setKey(name, value)
    }

    private companion object {
        val KEY_PARAMS = listOf("level", "room", "chapter")
    }
}
