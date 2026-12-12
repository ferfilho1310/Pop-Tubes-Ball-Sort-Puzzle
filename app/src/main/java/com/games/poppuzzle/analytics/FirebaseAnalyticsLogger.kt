package com.games.poppuzzle.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Envia os eventos ao Google Analytics for Firebase.
 * O Firebase inicia sozinho (antes da Activity e, portanto, antes do UMP), e o UMP repassa o
 * consentimento da UE ao modo de consentimento. Fora da UE vale o padrão: coleta permitida.
 */
class FirebaseAnalyticsLogger(context: Context) : AnalyticsLogger {
    private val firebase = FirebaseAnalytics.getInstance(context)

    override fun log(event: String, params: Map<String, Any>) {
        val bundle = Bundle()
        params.forEach { (k, v) ->
            when (v) {
                is Long -> bundle.putLong(k, v)
                is Int -> bundle.putLong(k, v.toLong())
                is Double -> bundle.putDouble(k, v)
                is Boolean -> bundle.putLong(k, if (v) 1L else 0L)
                else -> bundle.putString(k, v.toString())
            }
        }
        firebase.logEvent(event, bundle)
    }

    override fun setUserProperty(name: String, value: String) = firebase.setUserProperty(name, value)
}
