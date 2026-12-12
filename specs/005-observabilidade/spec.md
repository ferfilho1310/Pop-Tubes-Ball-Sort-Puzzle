# 005 · Observabilidade e saúde (Crashlytics + Analytics + debug)

Padrão obrigatório de todos os projetos (ver skill android-casual-game-skeleton, seção 2.1).

## O que foi feito
- `observability/Diagnostics.kt` (Kotlin puro): `CrashReporter`, `NoCrashReporter`, `Diagnostics` (trilha global) e
  `BreadcrumbAnalytics` (cada evento de análise vira trilha no Crashlytics; `level` vira chave personalizada).
- `observability/FirebaseObservability.kt`: `install(app)` liga StrictMode no debug, instala o Crashlytics e devolve o
  logger de análise; sem `google-services.json` tudo vira No* e o app roda igual.
- Plugins `google-services` e `firebase-crashlytics` 3.0.8 aplicados só quando `app/google-services.json` existe.
- Crashlytics desligado no debug e ligado no release (`firebase_crashlytics_collection_enabled` via placeholder).
- Trilhas nos pontos de risco: consentimento (UMP), init do AdMob, falhas de carga e exibição de anúncios.
- LeakCanary 2.14 só no debug.

## Como testar
1. Crash de teste (debug): `adb shell am start -S -n com.games.poppuzzle/.MainActivity --ez crashlytics_test true`;
   abrir o app de novo e ver o relatório em Firebase → Crashlytics (pode levar alguns minutos).
   A chamada liga a coleta de forma persistente nesse aparelho; desinstale para voltar ao padrão do debug.
2. Eventos: `adb shell setprop debug.firebase.analytics.app com.games.poppuzzle` + Firebase → DebugView.
3. LeakCanary: aparece um ícone "Leaks" no aparelho ao rodar o debug; abrir se notificar vazamento.

## Critérios de aceite
- [x] Testes `BreadcrumbAnalyticsTest` e `GameEventsTest` passam.
- [x] Política de privacidade cita Crashlytics.
- [ ] Crash de teste visto no console.
- [ ] Android vitals e relatório de pré-lançamento revisados a cada versão.
