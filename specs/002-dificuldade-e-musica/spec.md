# Spec 002: Curva de dificuldade e música ambiente

**Status:** implementado (07/12/2026) · **Depende de:** spec 001

## Por quê
Na v1 as fases ficavam maiores com o tempo, mas o embaralhamento era aleatório: uma fase da 300 podia ser tão fácil quanto uma da 30. Falta a sensação de desafio crescente que segura o jogador. Também faltava trilha sonora: uma música calma ajuda a sessão a durar mais em jogos de puzzle.

## Histórias de usuário

### US9: Desafio crescente (P1)
Como jogador, quero que as fases fiquem mais difíceis à medida que avanço, com momentos de alívio, para sentir que estou evoluindo.

**Aceite**
- As fases 1 a 10 são as mais fáceis possíveis para o número de cores.
- A dificuldade média sobe a cada bloco de 100 fases até a fase 400 e se mantém alta depois.
- A cada 5 fases há uma fase de respiro (uma cor a menos e o tabuleiro mais fácil).
- A partir da 27, a cada 10 fases (27, 37, 47...) há uma fase **Desafio** com só 1 tubo vazio, sinalizada na tela.
- Toda fase continua com solução comprovada.

### US10: Música relaxante (P2)
Como jogador, quero uma música calma e baixa de fundo, que eu possa desligar.

**Aceite**
- Música instrumental em loop contínuo, sem pausa ou estalo na emenda.
- Volume baixo (25% do volume de mídia) e controlado pelos botões de volume do aparelho.
- Toca só com o jogo na tela: pausa ao sair do app ou desligar a tela.
- Opção "Música" na tela inicial, salva entre sessões (ligada por padrão).
- Composição original gerada por código, sem direitos de terceiros.

## Como foi feito
- `Difficulty` (core) simula um "jogador casual": prefere bola sobre a mesma cor e completar tubos, não volta a posições já vistas e faz 8% de jogadas ao acaso. A taxa de travamento em 40 partidas simuladas é a régua de dificuldade.
- `LevelGenerator.specFor(n)` define cores, tubos vazios e o quantil alvo. Para cada fase são avaliados 10 tabuleiros candidatos, e o escolhido é o do quantil alvo (0 = o mais fácil, 0,9 = quase o mais difícil). O tamanho da solução desempata quando a régua satura.
- Curva medida (taxa de travamento do jogador simulado nas fases normais): 1–100: 12% · 101–200: 54% · 201–300: 79% · 301+: acima de 94%. Desafios: 70% a 100%.
- Música: `tools/music/compose_ambient.py` gera `res/raw/ambient_loop.ogg` (64 s, Ré maior, pad + baixo + sininhos pentatônicos, reverb circular). Tag `ANDROID_LOOP` e `isLooping` garantem o loop. `MusicPlayer` segue o ciclo de vida da Activity.

## Fora do escopo
Efeitos sonoros (toque, encaixe, vitória), mais de uma faixa, ducking durante anúncios (entra com o AdMob).
