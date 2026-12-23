# 008 · Nova tela inicial (hierarquia + motion design)

## Problema
Botões empilhados com o mesmo peso (Jogar, Desafio diário, Remover anúncios, nuvem, conquistas, 3 ajustes):
nada guiava o olho e o "Remover anúncios" aparecia solto entre os outros.

## Layout
- Barra de cima: 🏆 Conquistas (lugar reservado mesmo sem Play Games), ☁️ nuvem com ponto de status
  (verde salvo, âmbar entrar, azul piscando sincronizando, vermelho erro) e ⚙️ Configurações.
- Centro: logo + título; **um** botão principal "Jogar · Fase N".
- Abaixo: dois cartões **sempre do mesmo tamanho** (metade da linha, 96dp de altura) e com o mesmo peso
  visual (fundo escuro, borda em degradê): **Desafio diário** (selo 🔥 com a sequência) e **Remover anúncios**
  (selo com o preço da Play). O Jogar continua sendo o único elemento chamativo.
  Sem produto à venda (não cadastrado ou já comprado) o Desafio fica sozinho, centralizado, sem esticar.
- Rodapé: convite para entrar no Play Games, ou "✓ Sem anúncios entre fases" depois da compra.
- Ajustes (música, vibração, daltônico, opções de privacidade) num painel de baixo (ModalBottomSheet).

## Movimento
- Entrada escalonada: 6 blocos, 70ms entre eles, sobem 28dp com mola (amortecimento 0,75).
- Logo flutua ±6dp / ±1,5° em 2,4s; botão Jogar respira (escala 1,5% + halo) em 1,8s.
- Toque: escala 0,94 e volta com mola pouco amortecida (0,45).
- Selo 🔥 pulsa quando há sequência; brilho atravessa o cartão Remover anúncios a cada 4,2s.
- Quando o preço chega da Play, o cartão de compra abre da esquerda (expandHorizontally com mola)
  e o Desafio desliza do centro para o lado.
- Textos cabem em 360dp de largura (títulos 14sp, subtítulos curtos, reticências por segurança).
- Trocas de estado com AnimatedContent (cartões, preço/pendente, ícone de conquistas).
- "Remover animações" do Android zera as durações; no preview do Studio a entrada já começa visível.

## Prévia
`store/home-redesign/` (estados e vídeo de 6s). Previews no Studio: Início, Início · produto ainda não
cadastrado, Início · sem anúncios e salvo na nuvem.
