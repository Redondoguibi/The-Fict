# Minério, equipamentos, Soul Blocks, itens e exploração livre

## Conceito
Não há progressão por quests, bosses, fases de Sift Tides ou sistema de energia de souls. Há exploração livre e recursos acessíveis por mineração/coleta vanilla-like. Loot **somente de recursos naturais e itens vanilla/do próprio mod**, com **alguns advancements** possíveis.

## Novo minério — definido pelo criador
- Mineral visualmente semelhante a **ouro**, apontado nas rochas amarelo-alaranjadas da missão inicial envolvendo Echo Golems sem Soul Blocks.
- Deve gerar **naturalmente em rochas** do Sift (não só como prêmio de missão); **raro**.
- Ferramenta mínima: **picareta de diamante**.
- Drop principal: **pepitas cruas** do material (nome oficial/descritivo a confirmar pela pesquisa).
- Processar para **lingotes e blocos**, e formas adicionais **existentes no jogo**, sem nomes inventados apresentados como canônicos.
- Usos: **construção, ferramentas, armaduras e equipamentos básicos**; **tier de netherita**, não superior.
- **Armadura:** cada peça equipada concede **+1 ponto de vida máxima**, equivalente a **meio coração**. Quatro peças dão **+4 HP máximos / +2 corações**. Implementar atributo via equipamento para que o bônus seja retirado ao desequipar; não duplicar ao salvar/carregar.

### Pesquisa pendente sem perguntar ao criador
Localizar a cena/objetivo MCD2 citada, identificar a rocha/minério e seu nome canônico, se existir; não usar nomes `Siftite`, `Charoite` ou similares apenas porque outro mod de fã assim os chama. Fontes sobre Echo Golems e sua missão:
- https://minecraft.wiki/w/Dungeons_II%3AEcho_Golem
- https://www.dungeonsdb.com/quests/lost-harmonies

## Soul Blocks — objetos reais
- Um **Soul Block** é **removido por right-click** no Echo Golem, que imediatamente é convertido em **bloco de estátua**, deixando de existir como entidade.
- Usar Soul Block na estátua **reativa** o golem e remove a estátua, conservando estado quando apropriado.
- Testes contra dupe e race condition: dois jogadores interagindo, pistões/explosão/remoção e unload do chunk.
- Não criar barra de souls, equipamentos que gastam energia de souls ou crafting RPG por inferência.

## Blocos e itens naturais
Todos os blocos da dimensão podem ser minerados e usados pelo jogador; registrar drops, receitas e variantes que existam em MCD2 ou sejam adaptações mínimas necessárias. Não gerar minérios vanilla.

## Recompensas de exploração
Não adicionar baús e estruturas não aprovados para colocar loot. Drops vêm de blocos/recursos/fauna e portais. Alguns **advancements** opcionais são aceitos, sem campanha narrativa.

## Sem itens extras inventados
Não desenvolver talismãs, artefatos ou armas exóticas de Dungeons, upgrades além da netherita, recursos de bosses, chaves, portais construíveis ou conteúdo de RPG sem requisito explícito.

## Critérios de teste
- Minério raro presente na geração e obtido com picareta de diamante.
- Pepitas cruas, lingotes, blocos e equipamentos necessários se comportam como planejado.
- Bônus de armadura de 1 HP por peça funciona também em multiplayer, logout, troca e quebra de item.
- Soul Block converte golem-entidade em estátua-bloco e vice-versa sem dupe nem despawn.
- Loot exclusivamente conforme fauna/mundo e sem estruturas extras.
