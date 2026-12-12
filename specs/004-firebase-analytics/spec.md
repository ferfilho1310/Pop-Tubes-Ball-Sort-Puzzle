# 004 · Google Analytics for Firebase

## Objetivo
Medir retenção e progresso dos jogadores e gerar eventos que o Google Ads possa usar como conversão
(otimizar campanhas por jogadores que jogam de verdade, não só por instalação).

## Configuração
- `app/google-services.json` do projeto Firebase `pop-tubes` (pacote `com.games.poppuzzle`). Fica fora do Git
  (repositório público): cada máquina coloca o seu.
- Plugin `com.google.gms.google-services` 4.6.0 e Firebase BoM 35.3.0 com `firebase-analytics`.
- O Firebase inicia sozinho antes da Activity, então antes do UMP; o UMP repassa o consentimento da UE ao modo de
  consentimento do Google. Fora da UE vale o padrão (coleta permitida).
- Ativar o modo de consentimento no AdMob (Privacidade e mensagens) e vincular AdMob, Google Ads e Play ao Firebase.

## Eventos
| Evento | Quando | Parâmetros |
|---|---|---|
| `level_start` (recomendado) | fase aberta (uma vez por fase aberta) | `level_name`, `level`, `challenge` |
| `level_end` (recomendado) | fase vencida | `level_name`, `level`, `success`=1, `moves`, `par`, `stars`, `challenge` |
| `complete_level_N` | 1ª vez que vence a fase N ∈ {5,10,20,30,50,100,200,500,1000} | `level` |
| `level_restart` | botão reiniciar | `level`, `moves` |
| `reward_earned` | anúncio premiado concluído | `reward_type` (more_undos, extra_tube, skip_level), `level` |
| `setting_changed` | música, vibração ou daltônico | `setting`, `enabled` |
| `ad_impression` etc. | automático pelo AdMob vinculado | — |

Propriedade do usuário `max_level` em faixas (001-009, 010-024, …, 1000+).

## Critérios de aceite
- [x] Lógica de eventos em Kotlin puro (`GameEvents`), testada com JUnit (`GameEventsTest`).
- [x] `GameController` recebe `AnalyticsLogger` (padrão `NoAnalytics` para previews e testes).
- [x] Marcos não se repetem ao rejogar fases antigas.
- [x] Política de privacidade atualizada.
- [ ] Ver os eventos no DebugView (`adb shell setprop debug.firebase.analytics.app com.games.poppuzzle`).
- [ ] Marcar `complete_level_10` como evento principal (key event) e importar no Google Ads.
