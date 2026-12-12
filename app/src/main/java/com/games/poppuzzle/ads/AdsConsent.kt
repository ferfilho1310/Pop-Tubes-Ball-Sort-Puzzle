package com.games.poppuzzle.ads

import com.games.poppuzzle.observability.Diagnostics
import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Consentimento (Google UMP) e inicialização do AdMob, na ordem que a política exige:
 * 1. pergunta o consentimento quando a lei pede (Europa, Reino Unido, alguns estados dos EUA);
 * 2. só depois inicia o SDK de anúncios e chama [onAdsReady] (que pré-carrega os anúncios).
 */
class AdsConsent(context: Context) {

    private val appContext = context.applicationContext
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(appContext)
    private val started = AtomicBoolean(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _privacyOptionsRequired = MutableStateFlow(false)

    /** Se true, a tela inicial precisa mostrar o botão "Opções de privacidade" (exigência da UMP). */
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    /** Chamar no onCreate da Activity. */
    fun gather(activity: Activity, onAdsReady: () -> Unit) {
        val params = ConsentRequestParameters.Builder().build()
        consent.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    formError?.let {
                        Log.w(TAG, "Formulário de consentimento: ${it.message}")
                        Diagnostics.log("consent: erro no formulário: ${it.message}")
                    }
                    Diagnostics.log("consent: canRequestAds=${consent.canRequestAds()}")
                    updatePrivacyOptions()
                    if (consent.canRequestAds()) start(onAdsReady)
                }
            },
            { error ->
                Log.w(TAG, "Consentimento não atualizado: ${error.message}")
                Diagnostics.log("consent: não atualizado: ${error.message}")
            },
        )
        // Consentimento de uma sessão anterior já permite anúncios: não precisa esperar a rede.
        if (consent.canRequestAds()) start(onAdsReady)
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            formError?.let { Log.w(TAG, "Opções de privacidade: ${it.message}") }
        }
    }

    private fun updatePrivacyOptions() {
        _privacyOptionsRequired.value =
            consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun start(onAdsReady: () -> Unit) {
        if (!started.compareAndSet(false, true)) return
        scope.launch {
            Diagnostics.log("ads: MobileAds.initialize")
            MobileAds.initialize(appContext) {}
            launch(Dispatchers.Main) { onAdsReady() }
        }
    }

    private companion object {
        const val TAG = "AdsConsent"
    }
}
