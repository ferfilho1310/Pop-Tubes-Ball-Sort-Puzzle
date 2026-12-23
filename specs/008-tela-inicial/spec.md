# 008 · Nova tela inicial (hierarquia + motion design)

## Problema
Botões empilhados com o mesmo peso (Jogar, Desafio diário, Remover anúncios, nuvem, conquistas, 3 ajustes):
nada guiava o olho e o "Remover anúncios" aparecia solto entre os outros.

## Layout
- Barra de cima: 🏆 Conquistas (lugar reservado mesmo sem Play Games), nuvem e ⚙️ Configurações.
  Nuvem desconectada: botãozinho "☁️ Salvar progresso" com ponto âmbar pulsando (erro: "Tentar de novo",
  ponto vermelho); toque = entrar no Play Games. Conectada: encolhe (SizeTransform com mola) para o ícone
  redondo com ponto verde (azul piscando enquanto sincroniza).
- Centro: logo + título; **um** botão principal "Jogar · Fase N".
- Abaixo do título: **três botões do mesmo tamanho** (largura total até 360dp, 72dp de altura, pílula):
  **Jogar** (rosa, cheio, respira), **Desafio diário** (escuro, borda âmbar, selo 🔥 N) e **Remover anúncios**
  (escuro, borda dourada/rosa, selo com o preço). A hierarquia vem só da cor; o tamanho é igual.
  Sem produto à venda (não cadastrado ou já comprado) o botão de compra simplesmente não aparece.
- Rodapé: só "✓ Sem anúncios entre fases" depois da compra (o convite do Play Games saiu daqui).
- Ajustes (música, vibração, daltônico, opções de privacidade) num painel de baixo (ModalBottomSheet).

## Movimento
- Entrada escalonada: 6 blocos, 70ms entre eles, sobem 28dp com mola (amortecimento 0,75).
- Logo flutua ±6dp / ±1,5° em 2,4s; botão Jogar respira (escala 1,5% + halo) em 1,8s.
- Toque: escala 0,94 e volta com mola pouco amortecida (0,45).
- Selo 🔥 pulsa quando há sequência; brilho atravessa o botão Remover anúncios a cada 4,2s.
- Quando o preço chega da Play, o botão de compra desce abrindo espaço (expandVertically com mola) e aparece.
- Textos com uma linha só e reticências por segurança.
- Trocas de estado com AnimatedContent (cartões, preço/pendente, ícone de conquistas).
- "Remover animações" do Android zera as durações; no preview do Studio a entrada já começa visível.

## Prévia
`store/home-redesign/` (estados e vídeo de 6s). Previews no Studio: Início, Início · produto ainda não
cadastrado, Início · sem anúncios e salvo na nuvem.
