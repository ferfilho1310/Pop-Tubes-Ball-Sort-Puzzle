# Pop Tubes: Ball Sort Puzzle

Jogo de puzzle casual para Android: separe as bolas coloridas nos tubos até cada tubo ficar com uma cor só. As fases são curtas, a progressão não acaba e o jogo funciona offline. A monetização planejada é com AdMob (anúncio premiado e intersticial) e uma compra para remover anúncios.

## Como se joga

- Toque num tubo para pegar a bola do topo e toque em outro para soltá-la.
- A bola só pode cair num tubo vazio ou sobre uma bola da mesma cor, e cada tubo comporta 4 bolas.
- A fase termina quando todo tubo está vazio ou cheio com uma cor só.
- Ajudas: 3 desfazer grátis por fase, +1 tubo vazio e pular fase (depois de 2 reinícios).

## O que já está pronto

- Regras do jogo, desfazer, reiniciar, tubo extra e detecção de "sem movimentos".
- **1.500 fases** geradas antes de publicar, todas com solução comprovada por um solver. A dificuldade sobe de 3 até 11 cores, com uma fase mais fácil a cada 5. Depois da última, as fases se repetem com as cores trocadas.
- Telas em Jetpack Compose: início, jogo e vitória com 1 a 3 estrelas.
- Animações desenhadas em Canvas: a bola sobe ao ser selecionada e voa em arco até o destino; o tubo treme no toque inválido e brilha quando fica completo.
- Modo daltônico (símbolo em cada cor) e vibração, com as preferências salvas.
- Textos em português (pt-BR) e inglês.
- Previews do Compose, incluindo um **jogável no modo interativo** do Android Studio.
- Testes unitários com JUnit para as regras, o solver, o gerador e a lógica da tela.

## Stack

| Área | Escolha |
|---|---|
| Linguagem | Kotlin |
| UI | Jetpack Compose (Material 3) + Canvas |
| Arquitetura | Single-activity, ViewModel + `StateFlow`, fluxo unidirecional |
| Lógica do jogo | Módulo `:core:game` em Kotlin puro (sem Android) |
| Persistência | SharedPreferences, atrás da interface `ProgressStore` |
| Testes | JUnit 4 |
| Build | Gradle (Kotlin DSL) com version catalog, AGP 9 |
| Android | minSdk 24, targetSdk 37 |

## Estrutura

```
app/                         App Android
  src/main/assets/levels.txt   As 1.500 fases (geradas, não edite à mão)
  src/main/java/com/games/poppuzzle/
    MainActivity.kt            Navegação entre início e jogo
    PopTubesApp.kt             AppContainer (dependências do app)
    ads/                       Interface de anúncio premiado
    data/                      Fases (assets) e progresso
    ui/game/                   GameController, GameViewModel, BoardCanvas, GameScreen
    ui/home/                   Tela inicial
    ui/theme/                  Cores, paleta das bolas e tema
    ui/Previews.kt             Previews do Compose
core/game/                   Regras, solver A*, gerador e formato das fases
specs/                       Documentos de SDD (constituição, spec, plano, tarefas)
```

## Como rodar

1. Abra o projeto no Android Studio e faça o **Sync** do Gradle.
2. Rode a configuração `app` num emulador ou celular.

Testes unitários:

```
./gradlew :core:game:test :app:testDebugUnitTest
```

Gerar as fases de novo (por exemplo, depois de mexer na curva de dificuldade em `LevelGenerator.colorsFor`):

```
./gradlew :core:game:generateLevels
```

## Desenvolvimento orientado a especificação (SDD)

O projeto segue o fluxo de spec-driven development. Os documentos ficam em `specs/`:

- `constitution.md`: princípios que valem para todo o projeto.
- `001-ball-sort/spec.md`: o que o jogo faz (histórias de usuário e critérios de aceite).
- `001-ball-sort/plan.md`: como é construído, com as decisões técnicas.
- `001-ball-sort/tasks.md`: lista de tarefas com o progresso marcado.

## Próximos passos

- **Fase 4:** AdMob com consentimento (UMP), anúncio premiado, intersticial e compra "remover anúncios".
- **Fase 5:** prêmio diário, sequência de dias, sons e eventos do Firebase Analytics.
- **Fase 6:** ficha da Play Store, lançamento gradual e campanha para apps no Google Ads.

Por enquanto, os botões de ajuda (▶) entregam a recompensa direto, sem anúncio, por meio de `InstantRewardedAds`.
