# Spec 001 — Pop Tubes: Ball Sort Puzzle v1

**Status:** rascunho · **Branch:** `001-ball-sort`

## Resumo
Jogo de puzzle casual: o jogador separa bolas coloridas em tubos até cada tubo ter uma cor só. Fases curtas (1–2 min), progressão infinita e ajudas desbloqueadas por anúncio premiado. A monetização vem do AdMob e de uma compra "remover anúncios".

## Histórias de usuário

### US1 — Jogar uma fase (P1, MVP)
Como jogador, quero tocar num tubo e depois em outro para mover a bola do topo e organizar as cores.

**Aceite**
- Dado um tubo com bolas, quando toco nele, então a bola do topo sobe e fica destacada.
- Dada uma bola destacada, quando toco num tubo vazio ou cujo topo tem a mesma cor e há espaço, então a bola é movida com animação.
- Dada uma bola destacada, quando toco num tubo inválido, então o tubo treme, nada muda e a bola continua destacada.
- Dada uma bola destacada, quando toco no mesmo tubo, então a seleção é cancelada.
- Quando todo tubo estiver vazio ou cheio com uma cor só, então a fase termina com tela de vitória.

### US2 — Desfazer e reiniciar (P1)
Como jogador, quero desfazer movimentos e reiniciar a fase quando travar.

**Aceite**
- Cada fase dá 3 desfazer grátis. Acabou, o botão oferece +3 por anúncio premiado.
- Reiniciar é grátis e ilimitado e volta ao estado inicial da fase.
- Quando não há mais movimento válido, o jogo avisa "Sem movimentos" e oferece desfazer, reiniciar ou +1 tubo.

### US3 — Progressão (P1)
Como jogador, quero avançar por fases cada vez mais difíceis e continuar de onde parei.

**Aceite**
- O progresso (fase atual) fica salvo ao fechar o app.
- A fase N é a mesma para todos os jogadores.
- A dificuldade sobe em ondas: a cada 5 fases, uma é mais fácil que a anterior.

### US4 — Ajudas premiadas (P1)
Como jogador, quero assistir um anúncio para ganhar ajuda quando estiver travado.

**Aceite**
- +1 tubo vazio: uma vez por fase, por anúncio premiado.
- Pular fase: disponível depois de 2 reinícios na mesma fase.
- A recompensa só é dada quando o SDK confirma que o anúncio foi assistido até o fim.
- Sem anúncio carregado ou sem rede, o botão fica desabilitado com o texto "Indisponível agora".

### US5 — Intersticial entre fases (P2)
**Aceite**
- Só a partir da fase 5, uma vez a cada 3 vitórias.
- No mínimo 90 s entre dois intersticiais.
- Não aparece se o jogador assistiu um premiado nos últimos 60 s.
- Não aparece para quem comprou "remover anúncios".

### US6 — Remover anúncios (P2)
**Aceite**
- Compra única (não consumível) pelo Google Play Billing.
- Remove intersticiais e banners. Os premiados continuam disponíveis como opção.
- "Restaurar compra" funciona ao reinstalar o app.

### US7 — Prêmio diário e sequência (P3)
**Aceite**
- Ao abrir o app pela primeira vez no dia, o jogador ganha 1 desfazer extra para guardar (máximo de 10 guardados).
- O contador de dias seguidos aparece na tela inicial e zera se o jogador ficar um dia sem jogar.

### US8 — Acessibilidade e idioma (P2)
**Aceite**
- Opção de modo daltônico que desenha um símbolo diferente em cada cor.
- O app segue o idioma do aparelho (PT-BR ou EN, padrão EN).
- Opções para ligar e desligar som e vibração.

## Requisitos funcionais
- **FR-001** Cada tubo comporta 4 bolas.
- **FR-002** Uma fase tem C cores (3 ≤ C ≤ 12) e C + 2 tubos, dois deles vazios no início.
- **FR-003** Cada movimento leva uma bola, a do topo.
- **FR-004** Um movimento só é válido se o tubo de destino estiver vazio, ou tiver topo da mesma cor e menos de 4 bolas.
- **FR-005** Toda fase publicada tem solução, e o número mínimo de movimentos dela é conhecido.
- **FR-006** O jogo funciona inteiro sem conexão, exceto anúncios e compra.
- **FR-007** O consentimento (UMP) é pedido antes de qualquer requisição de anúncio.

## Critérios de sucesso
- **SC-001** Retenção no dia seguinte (D1) ≥ 35% e no sétimo dia (D7) ≥ 12% no teste fechado e no primeiro mês.
- **SC-002** Sessão média ≥ 8 min.
- **SC-003** ≥ 20% dos jogadores ativos assistem pelo menos 1 premiado por dia.
- **SC-004** Crash e ANR abaixo dos limites do Android vitals.
- **SC-005** Nenhuma reclamação de política do AdMob nos primeiros 90 dias.

## Fora do escopo (v1)
Moedas e loja interna, skins, ranking online, multiplayer, níveis desenhados à mão, iOS.

## Dúvidas abertas
- Resolvido: nome **Pop Tubes: Ball Sort Puzzle**, package `com.games.poppuzzle`.
- [NEEDS CLARIFICATION] Banner na tela inicial na v1: sim ou não? Sugestão: não, porque paga pouco e polui a tela.
- [NEEDS CLARIFICATION] Preço do "remover anúncios". Sugestão: equivalente a US$ 2,99, com preço regional.
