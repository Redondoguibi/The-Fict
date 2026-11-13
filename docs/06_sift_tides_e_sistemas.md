# Pesquisa histórica — Sift Tides e sistema de souls (EXCLUÍDOS)

**Decisão do criador:** **NÃO implementar Sift Tides** e **NÃO criar sistema de souls/energia do jogador**. Este arquivo mantém referências da pesquisa apenas para compreender diferenças entre Minecraft Dungeons II e a adaptação escolhida. **Não adicionar tarefas de implementação com base nele.**

## Presença em MCD2 — referência, não escopo
Fontes oficiais descrevem mudanças de maré/condições ambientais na dimensão [A]; documentação de comunidade identifica `Flow`, `Endure`, `Thrive` e efeitos em almas/cooldowns [B].
- https://news.xbox.com/en-us/2026/09/26/minecraft-dungeons-ii-the-sift-new-mechanics-better-exploration-and-more-official-xbox-podcast/
- https://minecraft.wiki/w/Dungeons_II%3ASift_Tides

## Exclusões diretas
- Nenhum ciclo programado de Flow/Endure/Thrive.
- Nenhuma fase que modifique automaticamente AI, spawns, regeneração, loot, neblina ou HUD por tide.
- Nenhum `TideManager`, `TideState`, `SavedData` de tide, sincronização de fase, artefatos que consomem souls, cooldowns de souls ou barra de energia.
- Nada de buffs/debuffs condicionados às tides.

## Atenção: Soul Blocks não são o mesmo que sistema de souls
Em MCD2, Echo Golems possuem **Soul Blocks** ligados à sua funcionalidade. Como Singer/Echo Golems e o contexto da missão são desejados, Soul Blocks podem existir como blocos/itens ou estado visual, se isso for necessário para representar a criatura. **Isso não implica mecânica de coleta/gasto de souls pelo jogador.**

Fontes secundárias para compreender contexto:
- https://minecraft.wiki/w/Dungeons_II%3AEcho_Golem
- https://minecraft.wiki/w/Dungeons_II%3ASoul_Block

## Questão visual independente
O autor quer **céu/iluminação fiéis ao MCD2**. Mudanças visuais que sejam parte de um ciclo de dia/noite, iluminação ou meteorologia reais poderão ser implementadas mediante prova visual, **mas não renomeadas como Tides** nem ligadas a mecânicas de souls.

## Status
Arquivo de referência; **nenhuma atividade de desenvolvimento**. Ver `14_decisoes_confirmadas.md`.
