# Constituição do Projeto — Pop Tubes

Princípios que valem para todas as specs, planos e tarefas deste repositório. Uma mudança aqui exige revisão das specs ativas.

## I. Lógica do jogo isolada e testável
- Toda regra do jogo (tubos, movimentos, vitória, desfazer, geração e solução de fases) vive no módulo `:core:game`, em Kotlin puro, sem dependência do Android.
- Nenhuma regra de jogo dentro de Composables ou ViewModels: eles só chamam o domínio.
- Cada regra nova nasce com teste JUnit antes da implementação (test-first).

## II. Stack fixa
- Kotlin, Jetpack Compose (Material 3), arquitetura single-activity.
- MVVM com fluxo unidirecional: `UiState` imutável exposto por `StateFlow`, eventos entram por funções do ViewModel.
- Injeção de dependência manual (`AppContainer`) enquanto o app for pequeno; Hilt só quando fizer falta.
- Persistência local simples (SharedPreferences atrás da interface `ProgressStore`). Sem backend próprio na v1.
- Testes unitários com JUnit 4.
- minSdk 24. targetSdk sempre o exigido pela Play Console no momento do envio.

## III. O jogador vem antes do anúncio
- Nenhum anúncio antes da fase 5.
- Anúncio premiado é sempre opcional e sempre entrega a recompensa prometida.
- Intersticial só em pausas naturais (entre fases), nunca no meio de uma jogada nem ao abrir o app.
- Nenhum layout que induza clique acidental (política do AdMob).
- O jogo funciona offline. Sem rede, as ajudas premiadas ficam indisponíveis com aviso claro, e nada trava.

## IV. Privacidade e conformidade
- Consentimento via Google UMP antes de inicializar o SDK de anúncios.
- Coleta mínima de dados: Firebase Analytics só com os eventos listados no plano.
- Formulário de Segurança dos Dados da Play sempre atualizado quando entrar um SDK novo.

## V. Desempenho e qualidade
- 60 fps nas animações em aparelho intermediário.
- Abertura a frio abaixo de 2 s.
- Taxas de crash e ANR abaixo dos limites do Android vitals.
- Toda fase publicada tem solução comprovada pelo solver.

## VI. Acessibilidade
- Modo daltônico (símbolo em cada bola) disponível desde a v1.
- Alvos de toque com no mínimo 48 dp.
- Textos em PT-BR e EN desde a v1, todos em `strings.xml`.

## VII. Fluxo SDD
1. `spec.md`: o quê e por quê, sem tecnologia.
2. `plan.md`: como, com decisões técnicas justificadas.
3. `tasks.md`: tarefas pequenas, ordenadas, com testes primeiro.
4. Dúvidas abertas ficam marcadas como `[NEEDS CLARIFICATION]` e bloqueiam a tarefa ligada a elas.
