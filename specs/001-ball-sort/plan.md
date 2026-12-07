# Plano técnico — Spec 001 Pop Tubes v1

> **Decisões da implementação (07/12/2026)**, que substituem o texto original onde houver conflito:
> - Módulos: `:app` e `:core:game`. O gerador roda pela tarefa `./gradlew :core:game:generateLevels` (sem módulo `:tools`).
> - Fases em `app/src/main/assets/levels.txt` (formato de texto do `LevelCodec`), 1.500 fases; depois disso o `LevelBook` repete da metade em diante com as cores trocadas.
> - Solver A* (peso 1 = mínimo exato; peso 2–4 nas fases grandes, então o "par" é uma solução boa, não sempre a mínima).
> - DI manual (`AppContainer`), SharedPreferences (`ProgressStore`), JUnit 4.
> - A lógica da tela fica em `GameController` (Kotlin puro, testado); `GameViewModel` só repassa.
> - Anúncio premiado atrás da interface `RewardedAds`; por enquanto `InstantRewardedAds` entrega a recompensa sem anúncio.

## Stack
| Área | Escolha | Motivo |
|---|---|---|
| Linguagem | Kotlin | padrão Android |
| UI | Jetpack Compose + Canvas | o jogo é 2D simples e não precisa de motor |
| Animação | `Animatable` + `animateFloatAsState` | controle fino de cada bola |
| DI | Hilt | padrão Jetpack |
| Persistência | DataStore (Preferences) | poucos dados e chave-valor |
| Anúncios | Google Mobile Ads SDK + UMP | AdMob |
| Mediação | AppLovin, Unity, Meta via adaptadores do AdMob | aumenta o eCPM (entra depois do MVP) |
| Compra | Google Play Billing Library | remover anúncios |
| Analytics/crash | Firebase Analytics + Crashlytics | funil por fase |
| Testes | JUnit 5 em `:core:game`; Compose UI Test em `:app` | lógica com cobertura alta |

## Módulos
```
:core:game     Kotlin/JVM puro: modelo, regras, solver, gerador
:tools:levelgen  aplicação JVM que gera levels.json usando :core:game
:app           Android: UI, ViewModels, anúncios, billing, persistência
```

## Modelo de domínio (`:core:game`)
```kotlin
@JvmInline value class BallColor(val id: Int)

data class Tube(val balls: List<BallColor>, val capacity: Int = 4) {
    val top get() = balls.lastOrNull()
    val isFull get() = balls.size == capacity
    val isSolved get() = balls.isEmpty() || (isFull && balls.all { it == balls[0] })
}

data class Board(val tubes: List<Tube>) {
    fun canMove(from: Int, to: Int): Boolean
    fun move(from: Int, to: Int): Board          // imutável, devolve um novo Board
    fun validMoves(): List<Move>
    val isSolved get() = tubes.all { it.isSolved }
}

data class Move(val from: Int, val to: Int)

class GameSession(initial: Board, freeUndos: Int = 3) {
    // histórico (pilha de Board), desfazer, reiniciar, +1 tubo, contador de movimentos
}
```

## Solver
- BFS sobre estados de `Board`, com uma chave canônica que ordena os tubos para tratar como iguais estados que só diferem pela ordem dos tubos.
- Corte de estados inúteis: não mover uma bola de um tubo já resolvido, não mover de um tubo de cor única para um tubo vazio, não desfazer o movimento anterior.
- Limite de nós (ex.: 2 milhões). Se estourar, a fase é descartada.
- Devolve `SolveResult(solvable, minMoves, path)`. O `path` também serve para uma futura dica.

## Geração de fases (offline, na hora do build)
1. `:tools:levelgen` recebe `levelNumber`. A semente é fixa: `seed = levelNumber * 7919L`.
2. Tabela de dificuldade: o número de cores sobe aos poucos (fases 1–5: 3 cores; 6–20: 4; 21–50: 5; ... até 12), com uma "fase de respiro" a cada 5.
3. Embaralha as bolas e distribui nos C tubos. Os 2 últimos tubos ficam vazios.
4. Roda o solver. Descarta e tenta de novo se a fase não tiver solução, se `minMoves` estiver fora da faixa alvo da fase ou se já começar com tubo resolvido.
5. Grava `app/src/main/assets/levels.json` com 2.000 fases: `{n, colors, tubes:[[...]], minMoves}`.
6. Um teste de CI recarrega o JSON e roda o solver em uma amostra de fases.

Motivo de gerar offline: a fase N é idêntica para todos, não há custo de CPU no aparelho e a dificuldade é garantida antes do envio. Passando da fase 2.000, o app repete a partir da 500 com cores permutadas.

## Camada Android (`:app`)
- `MainActivity` hospeda um `NavHost` com as telas: `home`, `game/{level}`, `settings`.
- `GameViewModel` guarda a `GameSession` e expõe `GameUiState(board, selectedTube, undosLeft, extraTubeUsed, isWon, noMovesLeft)`.
- `BoardCanvas`: Composable que desenha os tubos e as bolas, calcula os alvos de toque e recebe a bola em voo como estado de animação separado.
- `LevelRepository` lê `levels.json` e mantém um cache em memória.
- `ProgressRepository` (DataStore) guarda: `currentLevel`, `savedUndos`, `streakDays`, `lastPlayDate`, `adsRemoved`, `colorBlind`, `sound`, `haptics`.

## Anúncios
- `ConsentManager` (UMP): roda no `onCreate` e só inicializa o `MobileAds` depois do consentimento.
- `AdsManager`: pré-carrega 1 premiado e 1 intersticial e recarrega depois de cada exibição. Expõe `rewardedReady: StateFlow<Boolean>`.
- `InterstitialPolicy`: regra pura e testável com `(level, winsSinceLast, lastInterstitialAt, lastRewardedAt, adsRemoved, now) -> Boolean`.
- IDs de teste em `debug` e IDs reais via `BuildConfig` em `release`.
- `app-ads.txt` publicado no domínio cadastrado na ficha da Play.

## Billing
- Produto `remove_ads` (compra única). `BillingManager` verifica as compras ao iniciar, confirma (acknowledge) e grava `adsRemoved`.

## Eventos de analytics
`level_start{n}`, `level_complete{n, moves, min_moves, time_s, undos}`, `level_restart{n}`, `no_moves{n}`, `rewarded_offer{type}`, `rewarded_complete{type}`, `interstitial_shown{n}`, `purchase_remove_ads`.

## Riscos
| Risco | Mitigação |
|---|---|
| Solver lento com muitas cores | limite de nós + geração offline |
| Intersticial derrubando a retenção | política configurável e ajuste pelo funil |
| Teste fechado de 14 dias atrasar o lançamento | não se aplica: a conta já existe |
| Visual genérico | cuidar da animação, do som e do efeito de "tubo completo" |
