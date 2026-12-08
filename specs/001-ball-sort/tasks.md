# Tarefas — Spec 001 Pop Tubes v1

Legenda: `[P]` = pode ser feita em paralelo com outras `[P]` da mesma fase. Tarefas de teste vêm antes da implementação.

## Fase 0 — Setup
- [x] T001 Criar o projeto com os módulos `:app`, `:core:game` (JVM) e `:tools:levelgen` (JVM application)
- [ ] T002 [P] Configurar version catalog, Hilt, Compose, JUnit 5 e ktlint/detekt
- [ ] T003 [P] Criar o projeto Firebase e adicionar Analytics e Crashlytics
- [ ] T004 [P] Criar o app no AdMob com os blocos premiado e intersticial, e guardar os IDs em `local.properties` para o `BuildConfig`

## Fase 1 — Domínio (US1, US2)
- [x] T010 [P] Testes de `Tube`: top, cheio, resolvido, capacidade
- [x] T011 [P] Testes de `Board.canMove` e `move`, incluindo todos os casos de FR-004
- [x] T012 Implementar `Tube`, `Board` e `Move` até os testes passarem
- [x] T013 Testes de `GameSession`: desfazer com limite, reiniciar, +1 tubo uma vez só, detecção de "sem movimentos"
- [x] T014 Implementar `GameSession`

## Fase 2 — Solver e gerador
- [x] T020 Testes do solver: fases triviais, fase sem solução e `minMoves` conhecido
- [x] T021 Implementar BFS com chave canônica, cortes e limite de nós
- [x] T022 Testes do gerador: mesma semente gera a mesma fase; toda fase gerada é resolvível
- [x] T023 Implementar a tabela de dificuldade e o gerador
- [x] T024 CLI do `:tools:levelgen` que grava `levels.json` com 2.000 fases
- [ ] T025 Teste de CI que valida uma amostra do `levels.json`

## Fase 3 — Jogo jogável (MVP: US1, US2, US3)
- [x] T030 `LevelRepository` (lê o JSON) e `ProgressRepository` (DataStore)
- [x] T031 `GameViewModel` + `GameUiState` com testes unitários
- [x] T032 `BoardCanvas`: layout responsivo dos tubos, desenho das bolas, toque
- [x] T033 Animações: bola sobe, faz o arco e cai; tubo inválido treme; efeito ao completar um tubo
- [x] T034 Telas home, jogo, vitória e "sem movimentos"
- [x] T035 Navegação e salvamento do progresso
- [ ] **Checkpoint:** jogar da fase 1 à 30 sem anúncio e testar com 3 pessoas

## Fase 4 — Monetização (US4, US5, US6)
- [x] T040 `AdsConsent` (UMP) e inicialização do `MobileAds`, com botão "Opções de privacidade"
- [x] T041 [P] Testes de `InterstitialPolicy`
- [x] T042 [P] `AdMobInterstitialAds` e `AdMobRewardedAds` com pré-carga e nova tentativa
- [x] T043 Ligar os premiados: +3 desfazer, +1 tubo, pular fase (ativa quando `admobRewardedId` for preenchido)
- [x] T044 Ligar o intersticial seguindo a política (AdMob real; IDs em `app/build.gradle.kts`)
- [ ] T045 `BillingManager`: compra e restauração do `remove_ads`
- [ ] T046 Publicar o `app-ads.txt` e ativar a mediação (depois da primeira semana com dados)

## Fase 5 — Retenção e polimento (US7, US8)
- [ ] T050 [P] Prêmio diário e sequência de dias
- [x] T051 [P] Modo daltônico com símbolos
- [ ] T052 [P] Sons, vibração e tela de configurações
- [x] T053 [P] Strings em PT-BR e EN
- [ ] T054 Eventos de analytics do plano

## Fase 6 — Lançamento
- [ ] T060 Medir desempenho: abertura a frio e fps (Macrobenchmark)
- [ ] T061 Ícone ✅ (adaptativo + monocromático + 512 px da loja), 8 capturas de tela, imagem de destaque e vídeo curto
- [ ] T062 Ficha da loja em PT-BR e EN, formulário de Segurança dos Dados e classificação etária
- [ ] T063 Teste interno, depois lançamento gradual: 20% → 50% → 100%
- [ ] T064 Revisão depois de 7 dias: funil por fase, D1/D7, eCPM e ajuste da política de intersticial

## Spec 002 — Dificuldade e música
- [x] T070 Régua de dificuldade (`Difficulty`) com jogador casual simulado + testes
- [x] T071 Curva `specFor`: início fácil, quantil crescente, respiros e fases Desafio + testes
- [x] T072 Regerar as 1.500 fases e medir a curva por bloco
- [x] T073 Selo "Desafio" na tela de jogo
- [x] T074 Compor a música ambiente (`tools/music/compose_ambient.py`) e conferir loop/estalos
- [x] T075 `MusicPlayer` com ciclo de vida e opção "Música" salva
