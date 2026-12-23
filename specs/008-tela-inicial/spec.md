# 008 · Nova tela inicial (hierarquia + motion design)

## Problema
Botões empilhados com o mesmo peso (Jogar, Desafio diário, Remover anúncios, nuvem, conquistas, 3 ajustes):
nada guiava o olho e o "Remover anúncios" aparecia solto entre os outros.

## Layout
- Barra de cima: 🏆 Conquistas (lugar reservado mesmo sem Play Games), ☁️ nuvem com ponto de status
  (verde salvo, âmbar entrar, azul piscando sincronizando, vermelho erro) e ⚙️ Configurações.
- Centro: logo + título; **um** botão principal "Jogar · Fase N".
- Abaixo: dois cartões do mesmo tamanho, **Desafio diário** e **Sem anúncios** (preço da Play).
  Sem produto à venda (não cadastrado ou já comprado) o Desafio diário ocupa a linha inteira.
- Rodapé: convite para entrar no Play Games, ou "✓ Sem anúncios entre fases" depois da compra.
- Ajustes (música, vibração, daltônico, opções de privacidade) num painel de baixo (ModalBottomSheet).

## Movimento
- Entrada escalonada: 6 blocos, 70ms entre eles, sobem 28dp com mola (amortecimento 0,75).
- Logo flutua ±6dp / ±1,5° em 2,4s; botão Jogar respira (escala 1,5% + halo) em 1,8s.
- Toque: escala 0,94 e volta com mola pouco amortecida (0,45).
- Chama 🔥 tremula quando há sequência; brilho atravessa o cartão Sem anúncios a cada 4,2s.
- Trocas de estado com AnimatedContent (cartões, preço/pendente, ícone de conquistas).
- "Remover animações" do Android zera as durações; no preview do Studio a entrada já começa visível.

## Prévia
`store/home-redesign/` (estados e vídeo de 6s). Previews no Studio: Início, Início · produto ainda não
cadastrado, Início · sem anúncios e salvo na nuvem.
