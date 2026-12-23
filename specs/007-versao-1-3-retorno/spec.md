# 007 · Versão 1.3: voltar todo dia (desafio diário, lembretes e conquistas)

## Histórias
- **US1 Desafio diário**: uma fase especial por dia, igual para todo mundo; vencer em dias seguidos aumenta a
  sequência (🔥). Não mexe na fase salva, não tem intersticial nem "pular".
- **US2 Lembretes**: notificação 1, 3 e 7 dias depois da última partida, só entre 9h e 21h. O texto muda:
  sequência em risco → desafio do dia → fase salva.
- **US3 Conquistas do Play Games**: 10 conquistas, desbloqueadas ao vencer fases e ao entrar no Play Games.

## Decisões
- `DayClock.today()` = dia local (java.util, funciona no minSdk 24). `DailyChallenge.levelFor(dia)` escolhe uma fase
  entre 150 e 1349 do livro (sempre com solução), sem repetir dentro de um mês.
- Sequência: `complete()` soma 1 se o último foi ontem, volta a 1 se pulou dia; vencer de novo no mesmo dia não conta.
- `PlayerStats` (SharedPreferences "stats"): vitórias em desafio, 3 estrelas, dados do diário. Vai para a nuvem do
  Play Games junto com a fase (`SaveData` com campos opcionais; contadores pelo maior valor, sequência de quem jogou
  por último).
- Lembretes com WorkManager 2.12.0 (`Reminders.schedule` no onStop, `cancel` no onStart). Permissão de notificação
  (Android 13+) pedida uma vez, na tela inicial, depois de 3 fases vencidas.
- Conquistas: regras em `Achievement.reached()` (Kotlin puro). IDs em `res/values/games_achievements.xml`;
  vazio = ignorada. Botão "🏆 Conquistas" só aparece com IDs configurados e Play Games conectado.
- Eventos: `daily_start`, `daily_complete` (streak), `daily_streak_3`, `daily_streak_7`, `notification_open`;
  propriedade `daily_streak` em faixas.

## Conquistas para criar na Play Console (Play Games Services → Conquistas)
| Chave no app | Nome (pt / en) | Descrição (pt / en) |
|---|---|---|
| achievement_level_10 | Primeiros passos / First steps | Vença 10 fases / Beat 10 levels |
| achievement_level_50 | Pegando o jeito / Getting the hang of it | Vença 50 fases / Beat 50 levels |
| achievement_level_100 | Centenário / Centurion | Vença 100 fases / Beat 100 levels |
| achievement_level_500 | Mestre das cores / Color master | Vença 500 fases / Beat 500 levels |
| achievement_level_1000 | Lenda dos tubos / Tube legend | Vença 1.000 fases / Beat 1,000 levels |
| achievement_challenge_10 | Sem medo do desafio / Fearless | Vença 10 fases Desafio / Beat 10 Challenge levels |
| achievement_three_stars_50 | Perfeccionista / Perfectionist | Ganhe 3 estrelas em 50 fases / Get 3 stars on 50 levels |
| achievement_daily_first | Hábito novo / New habit | Vença seu primeiro desafio diário / Beat your first daily challenge |
| achievement_daily_streak_7 | Semana em chamas / Week on fire | Sequência de 7 dias no desafio diário / 7-day daily streak |
| achievement_daily_streak_30 | Imparável / Unstoppable | Sequência de 30 dias no desafio diário / 30-day daily streak |

Depois de criar, copie o ID de cada uma (CgkI…) para `res/values/games_achievements.xml` e publique a configuração do
Play Games.

## Critérios de aceite
- [x] `DailyAndAchievementsTest` (dia local, fase do dia, sequência, diário não mexe na fase salva, conquistas,
      mesclagem da nuvem, horários dos lembretes) e os testes antigos passam: 44.
- [ ] Desafio diário jogável e com sequência no aparelho; botão some ("Feito hoje") depois de vencer.
- [ ] Notificação de teste: no Android Studio, App Inspection → Background Task Inspector → rodar o ReminderWorker.
- [ ] Conquistas aparecem no Play Games (IDs configurados; criadas na Play Console via import em store/achievements).
