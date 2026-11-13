# Fauna de The Sift, Singer e Echo Golems

## Escopo
Incluir **todas as criaturas nativas do Sift de MCD2**, salvo:
- **Todos os bosses**;
- Criaturas que servem apenas como **chaves de missão/portas**;
- **Sculkers rosa e laranja** cujos ataques prendem e puxam o jogador (identificar seus nomes exatos em gameplay antes de cadastrar entidades).

**Sem inventar** fauna ou implementar domesticação/reprodução novas. **Sem spawn natural de mobs vanilla** no Sift. Replicar o comportamento de MCD2, usando lógica vanilla-like quando possível.

## Singer — regras definitivas
- Surge **somente após o jogador ativar um portal**; associar um Singer persistente à entrada/saída do Sift quando apropriado.
- **Nunca despawna**; permanece perto do portal, **não se afasta** e **não o atravessa**.
- Passivo e **canta**.
- Quando atacado, **não foge**: emite canto que **empurra o agressor** e causa **um coração inteiro de dano (= 2 pontos de vida)** a cada cantada.
- Deve ter limite claro de distância de permanência e persistência salva, sem duplicar Singer a cada reconexão de portal.
- Em multiplayer, atribuir agressor certo ao empurrão/dano sem atingir espectadores por erro, salvo se gameplay de MCD2 justificar área.

## Echo Golem — regras definitivas
- **Spawn natural apenas em Singer's Meadow**.
- **Quando atacado, foge**.
- Echo Golem ativo é entidade que possui **Soul Block**.
- **Clique direito** no Echo Golem ativo remove **um Soul Block físico como item/bloco**, e o golem **vira uma estátua de bloco**; ele deixa de ser entidade.
- **Usar Soul Block na estátua** reativa o golem como entidade; remover estátua e colocar entidade de maneira consistente no servidor.
- Proteção contra duplicação de itens/entidades, race conditions de dois jogadores, descarregamento de chunks e perda de dados de entidade.
- **Soul Block não implica medidor de souls para o jogador**.

## Outros mobs
Inventário comunitário — conferir por fontes oficiais, capturas e gameplay antes de implementar:
- **Passivos citados**: Blub, Lootkin, Nuzzle, Prickle, Slabber, Trill, Tuner, Wobble (confirmar quais são fauna e quais são dispositivos de missão).
- **Sifters/hostis citados**: Nester, Pollinator, Seedling, Sentinel, Sprout, Bloombud, Fusefly, Hurler, Roamroot.
- **Sculkers**: Hunter, Scavenger, Stalker, Trapper etc. Distinguir por screenshot os **rosa/laranja que agarram/puxam** para excluí-los; o termo `sculker` não deve levar à remoção indiscriminada dos demais.
- **Bosses/minibosses** e criaturas-chaves: fora de escopo, inclusive se estiverem listados na wiki como habitantes de um bioma.
- Evitar mobs vanilla comuns, mesmo que apareçam em eventos de MCD2; o autor quer só a fauna da dimensão.

Fontes auxiliares (comunidade; **não** lista homologada):
- https://minecraft.wiki/w/Dungeons_II%3AThe_Sift
- https://minecraft.wiki/w/Dungeons_II%3AEcho_Golem
- https://minecraft.wiki/w/Dungeons_II%3ASinger
- https://mcserver-lab.com/en/articles/minecraft-dungeons-2-sift-lore/

## Portal e mobs
Tecnicamente o portal pode teletransportar criaturas, itens e veículos, além de jogadores. **Mobs nativos comuns evitam/fogem** da área de portal. **Singer e Echo Golems não fogem dele**, mas **evitam atravessar diretamente**. Se uma entidade cruzar por força externa, aplicar regra geral de teleporte sem quebrar jogo.

## Regras de spawning e Ichor
- Somente **mobs próprios do Sift** podem nascer naturalmente na dimensão.
- Echo Golem só em Singer's Meadow, Singer só por ativação de portal.
- Mobs nativos devem sofrer **o dano real de Ichor de MCD2**, exceto os **exatamente imunes no jogo**; não aplicar imunidade indiscriminada a toda fauna.
- AI parecida com o jogo, sem obrigatoriedade de habilidades ARPG artificiais.

## Implementação
`EntityType`, hitboxes, goals/AI, atributos e loot; modelos, sons, animações, rendering; regras de spawn e imunidades; estado de agressão e sincronização mínima. Gravar estatua/entidade convertida sem duplicações.

## Testes prioritários
1. Singer persiste, só surge na ativação de portal, permanece ancorado, e causa **2 HP** ao agressor por canto.
2. Echo Golem foge, é convertível por right-click em estátua, Soul Block sai uma única vez; reativação funciona em save e multiplayer.
3. Nada de mobs vanilla, bosses, chaves ou sculkers rosa/laranja de puxão na geração.
4. Mobs evitam entrada no portal corretamente.
5. Dano/imunidade de Ichor por espécie corresponde à referência pesquisada.
