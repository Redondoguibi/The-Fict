# Arquitetura NeoForge — The Fict (Minecraft 1.21.1)

**Base do projeto conferida via Corant:** Java 21, NeoForge 21.1.265, ModDevGradle 2.0.148, `mod_id=thefict`, pacote `com.redondoguibi.fict`. Código-fonte ainda no estado inicial durante a inspeção. Escopo de funcionalidade em `14_decisoes_confirmadas.md`.

## Organização Java sugerida
```text
com.redondoguibi.fict
├── TheFict.java
├── registry/         # Blocks, Items, Entities, Fluids, Sounds, Particles
├── world/dimension/  # registries, terrain, dimension keys and travel scale
├── world/gen/        # biomes, noise, features, portal placements
├── world/portal/     # Ancient City integration, note listener, pair linking
├── entity/           # Singer, Echo Golem, native MCD2 mobs
├── block/            # Echo Golem statue, Soul Block, terrain/ore
├── fluid/            # Ichor, collision, reactions, bucket
├── client/           # sky/rendering without lighting mixins, entity models
├── network/          # portal/entity synchronization
├── datagen/          # models, loot tables, tags, registry data
├── config/           # minimal server/client options
└── gametest/         # critical survival/multiplayer tests
```
**Não criar** `world/tides/`, souls HUD, boss system, quests/dungeons ou novos mobs não autorizados.

## Recursos/data packs
```text
src/main/resources/
├── assets/thefict/
│   ├── lang/en_us.json
│   ├── models/
│   ├── blockstates/
│   ├── textures/
│   └── sounds.json
└── data/thefict/
    ├── dimension/the_sift.json
    ├── dimension_type/the_sift.json
    ├── worldgen/biome/
    ├── worldgen/noise_settings/
    ├── worldgen/placed_feature/
    ├── worldgen/configured_feature/
    ├── worldgen/structure/
    ├── loot_table/
    ├── recipe/
    └── tags/
```
Paths e registries precisam ser conferidos no schema **1.21.1**, não copiados diretamente de outra versão.

## Dimensão e worldgen
- Gerador procedural **infinito** com **três biomas individuais do jogo** (ou inventário de biomas confirmado posteriormente), cada um de tamanho semelhante.
- Sem ravinas, minérios vanilla ou estruturas (exceto portais gerados). Cavernas, rios e lagos como em MCD2.
- Sc​​ulk em **Lullaby Hills**; distribuição em outras regiões somente após referência.
- Sem camas/âncoras funcionais nem respawn local.
- Preferir dimension JSON, noise settings, registry de biome e placed features no formato vanilla/NeoForge; usar chunk generator custom apenas se realmente necessário.

## Portal musical de Ancient City
- Cada Ancient City terá portal, via moldura central.
- Note blocks nas **posições MCD2**. Toques contabilizados **sem ordem**, dentro de **6 segundos**; número igual ao número de batidas do som a identificar por pesquisa.
- Use eventos de note block verificados na API 1.21.1 e sincronização somente para feedback client-side.
- Ao quebrar um dos note blocks, **fecha o portal do Overworld**; **não destruir o do Sift**.
- Porta/portal correspondente gerado no Sift, link persistido. Dimension ratio **Sift X/Z = Overworld X/Z ÷ 5**. Resolver colisões de múltiplas Ancient Cities e arredondamento sem perda de identidade do par.
- Teleporte de jogadores, mobs, itens, veículos e tratamento de passengers/leashes. Mobs nativos comuns evitam a entrada; Singer/Echo Golem não têm medo, mas não atravessam voluntariamente.
- Ativação cria Singer persistente ao lado do portal, sem duplicação ao reconectar.

## Ichor
- Fluido real com bucket, fonte e fluxo; coletável e utilizável em outras dimensões.
- **Velocidade de água**, **distância de lava** (confirmar `FlowingFluid` delays/distances para 1.21.1).
- Movimento de natação como água, **não respirável**; barcos desaparecem ao pegar fogo das almas.
- Contato água/lava gera pedra vermelha de Singer's Meadow.
- Dano e imunidade **exatamente como jogo**, valores a pesquisar; usar tags de entidades imunes e mecânicas no servidor.
- Testar líquidos entre chunks, updates, itens flutuantes, sonoridade e sincronização.

## Golem, estátua e Soul Block
- `EntityType` para Echo Golem ativo; `Block` para estátua inativa; `Item/Block` para Soul Block.
- Interagir com entidade (right-click) concede Soul Block e transforma em bloco, removendo entidade atômica e sem dupe.
- Usar Soul Block na estátua restaura entidade e consome bloco/item conforme lógica aprovada.
- Respeitar hitbox, local de spawn, orientação, variante/modelo e persistência quando virar bloco.
- **Spawn natural exclusivamente em Singer's Meadow**; foge quando atacado.

## Singer
- Criado apenas por **ativação** do portal, com ID de portal ligado, persistente e sem despawn.
- AI restringe raio ao portal e evita atravessar; não sai da área.
- Se atacado, faz canto que **empurra agressor e causa 2 HP** por canto, sem fugir.
- Persistência e conflito multiplayer/evitar Singer duplicado por reabrir portal.

## Mobs e minério
- Todos os nativos do jogo, exceto bosses, mobs-chave e sculkers rosa/laranja que prendem/puxam. Nenhum mob vanilla natural.
- Minério raro em pedra, picareta de diamante, pepitas cruas; variantes, lingotes e blocos; equipamentos de tier netherita.
- Atributo de armadura: **+1 HP máximo por peça**, removido corretamente no unequip. 4 peças = +4 HP.
- Não adicionar lore/objetos originais nem extra loot em estruturas inexistentes.

## Cliente e assets
- Visual/céu/sons com meta de fidelidade literal a MCD2.
- **Sem mixins de iluminação**. Investigar dimension effects e APIs client específicas antes de descartar recursos.
- Só `en_us`.
- Não embutir assets extraídos do jogo sem a autorização devida; necessidade de direitos é registrada em `10_qualidade_arte_legal.md`.

## Testes
- Gradle build, client e dedicated server.
- Varredura de vários chunks de dimensão infinita; sem minérios vanilla, ravinas e estruturas extras.
- Portal por toques **em qualquer ordem** dentro de 6 s, fecha ao quebrar note block, Sift portal permanece.
- Teleporte de cada tipo de entidade e escala de 1:5, várias Ancient Cities.
- Ichor, baldes, água/lava, barcos, natação/respiração, dano/imunidade.
- Remoção/reinstalação Soul Block de golem com dois jogadores, save/reload.
- Singer persistente com retaliatory song 2 HP, distância ao portal.
- Armaduras aumentam vida por peça, inclusive troca/quebra/logout.
- Teste com **1, 2, 3 e 4 jogadores**.
- Zero Sift Tides, bosses ou soul HUD.

## Documentação oficial
- https://docs.neoforged.net/docs/1.21.1/concepts/registries/
- https://docs.neoforged.net/docs/1.21.1/resources/
- https://docs.neoforged.net/docs/1.21.1/concepts/events/
- https://docs.neoforged.net/docs/1.21.1/misc/gametest/
- https://docs.neoforged.net/docs/fluids/ (**confirmar API 1.21.1**)
