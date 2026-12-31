# Resumo do mod (rascunho, sem nome ainda)

Mod só de servidor para NeoForge que gera o mundo antes de o jogador chegar, sem derrubar o TPS.
Alvo da versão 1: Minecraft 26.1.2 (ATM11).

- Freio: acelera ou reduz a geração conforme o tempo de tick.
- Cone: gera à frente de quem está viajando, mais longe quanto maior a velocidade.
- Tempo ocioso: gera devagar quando os jogadores estão parados ou minerando.

## Trabalhos parecidos
- **ViewDistanceTweaks** (Paper, GPL-3.0): já carrega chunks no caminho de jogadores rápidos e reage ao
  tempo de tick. Em servidor Paper, use ele. https://hangar.papermc.io/LucasTHCR/ViewDistanceTweaks
- **Better Chunk Loading** (Forge, Fabric, NeoForge até 1.21.1): prevê o movimento e carrega à frente.
  Incompatível com o SuperChunk, segundo o README do SuperChunk.
- **C2ME e SuperChunk**: geram chunks em paralelo. São complementares: eles geram mais rápido, este mod
  escolhe o que gerar e quando.

O que este mod acrescenta: a combinação para modpacks NeoForge em 26.1.2, onde não achamos equivalente
(busca de 30/12/2026, não exaustiva). Nenhum código desses projetos é copiado.
