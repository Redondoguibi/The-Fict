# The Fict — revisão seletiva de blocos com referências do MCD2

**Data:** 11/11/2026  
**Projeto:** Minecraft Java 1.21.1 / NeoForge · Namespace `thefict`  
**Escopo:** texturas autorais, variações e modelos de faces. **Java não foi editado.**

## Problemas encontrados na inspeção

A inspeção de 119 tiles existentes de 16×16 (de um total de 130 PNGs na pasta `textures/block/` antes desta revisão) indicou três defeitos nos blocos **autorais**: 
1. Uma única mancha geométrica enorme em vários solos e pedras, repetida a cada bloco.
2. Uso do mesmo desenho recolorido para materiais muito diferentes (areia, rocha, sculk, solo).
3. Modelos `cube_all` em blocos que já possuíam texturas separadas de topo e lateral.

Não foram sobrescritas as texturas do Mielon's já consideradas mais detalhadas, nem as recolorações anteriores de `sift_gold`.

## Referências de arte consultadas

### Diretamente na pasta local autorizada
`Dungeons (autorizado)/` foi usada **somente como referência visual**. Foram inspecionados os atlas:
- `WellspringPlains/.../T_MeadowAtlas.png` — relação entre massas de cor turquesa, coral e vermelho.
- `CarapaceA1/.../T_CarapaceBoulder.png`, `FoliageRedAtlas.png`, `Carapaces01.png` — areia, pedras, fósseis, vegetação de Carapace.
- `LushT1/.../T_LushBoulder.png` — separação entre pedra, vegetação e cores de solo.
- `WellspringPlains/.../T_TreeAtlas_Wellspring.png` — folhagens e troncos.
- `DeepDark/Props/Skulk/T_Sculk_Catalyst.png` — distribuição de contraste orgânico.
- `MeadowsA2/.../T_MeadowA2_BGTex.png` — variação sutil de cor da paisagem.

As imagens-fonte **não** foram copiadas para `assets/thefict`; o contato visual das referências foi salvo apenas na pasta temporária do computador.

### Links públicos
- https://minecraft.wiki/w/Dungeons_II%3ASinger%27s_Meadow — sculk vermelho, gramíneas azul-turquesa, árvores azuis.
- https://minecraft.wiki/w/Dungeons_II%3AHumbler_Huskland — pedra azul-escura, sand/poeira e fósseis.
- https://minecraft.wiki/w/Dungeons_II%3ALullaby_Hills — área de Lullaby Hills.
- https://minecraft.wiki/w/Dungeons_II%3ASculk — sculk saudável avermelhado em contraste com variantes escuras.
- https://blockbench.net/wiki/guides/minecraft-style-guide/ — diretrizes de pixel art.

## Arquivos de arte realmente alterados

**23 texturas RGBA 16×16**, preservando os nomes dos recursos:

- **Singer’s Meadow (6):** `meadow_red_sculk`, `meadow_red_sculk_side`, `meadow_pink_soil`, `meadow_teal_grass`, `meadow_teal_grass_side`, `meadow_blue_log_top`.
- **Humbler Huskland (7):** `huskland_blue_stone`, `huskland_blue_stone_cracked`, `huskland_orange_stone`, `huskland_red_stone`, `huskland_sand`, `huskland_sediment`, `huskland_fossil`.
- **Lullaby Hills (7):** `lullaby_cliff_rock`, `lullaby_pale_stone`, `lullaby_green_grass`, `lullaby_green_grass_side`, `lullaby_sculk`, `lullaby_sculk_vein`, `lullaby_luminous_stone`, `lullaby_moss` (8).
- **Outros (2):** `ichor_reaction_stone` e `echo_golem_statue`.

Observação: a contagem por categoria é **6 + 7 + 8 + 2 = 23**. Os recursos são ilustrações de pixel art feitas no projeto, não cópias de pixels/atlases do MCD2.

A arte nova privilegia pequenas placas e fraturas para rochas; estratificação para areia; fibras de madeira interrompidas; redes curtas para sculk; tonalidades frias e quentes associadas ao bioma; e detalhes de tamanho 1–4 pixels.

## Variação de textura na geração da paisagem

**7 blocos `cube_all`** receberam variantes aleatórias de modelo, formato suportado por **Minecraft Java 1.21.1**:

- `meadow_red_sculk`, `meadow_pink_soil`
- `huskland_blue_stone`, `huskland_orange_stone`, `huskland_red_stone`
- `lullaby_pale_stone`, `lullaby_sculk`

Para cada bloco, foram adicionados **2 PNGs alternativos e 2 modelos de bloco JSON**, totalizando **14 PNG + 14 JSON**. O blockstate padrão oferece uma lista de três modelos com mesmo peso e os valores `""` das propriedades existentes foram preservados.

Isso evita a repetição sistemática do **mesmo** padrão 16×16 em extensões de terreno. Não gera blocos novos nem mexe nos registries.

## Modelos corrigidos: topo, lateral e base

Foram corrigidos **3 modelos JSON**:
- `meadow_teal_grass`: topo gramíneo turquesa, lateral de grama/terra, base `meadow_pink_soil`.
- `lullaby_green_grass`: topo verde, lateral gramada, base `lullaby_soil`.
- `meadow_red_sculk`: topo de sculk, lateral do sculk, base do mesmo material.

Usam `minecraft:block/cube_bottom_top`, com `top`, `side`, `bottom` e `particle` presentes. As três alterações não exigem Java.

## Arte anterior, scripts e verificações

### Backups
- `docs/asset_backups/pre_nov11_block_selective/` — 23 PNGs anteriores.
- `docs/asset_backups/pre_nov11_variant_blockstates/` — os sete blockstates anteriores.
- `docs/asset_backups/pre_nov11_cube_face_models/` — os três modelos de bloco anteriores.

### Prévia gerada no próprio projeto
- `docs/asset_previews/nov11_block_refinement_compare.jpg` — anterior / novo / mosaico 3×3.
- `docs/asset_previews/nov11_block_variants_preview.png` — repetição simulada com três versões por bloco.
- `docs/asset_previews/block_review_current.jpg` — inspeção original dos blocos.

### Scripts
- `scripts/refine_bad_sift_blocks_nov11.py`
- `scripts/create_sift_block_pattern_variations.py`
- `scripts/fix_sift_block_cube_faces.py`
- `scripts/validate_nov11_block_art.py`

### Auditoria SHA-256
- `docs/assets_nov11_selective_block_refinement.csv`
- `docs/assets_nov11_block_variants.csv`
- `docs/assets_nov11_cube_face_models.csv`
- `docs/assets_nov11_block_qa_issues.csv`

Validação dedicada: **23 texturas + 14 PNGs alternativos + 14 modelos + 7 blockstates, zero erros**.

**Validação executada após edição:** `gradlew.bat --offline processResources --console plain --no-daemon` → **BUILD SUCCESSFUL**. `python scripts/validate_processed_resources.py` → **1.006 recursos com SHA-256 idêntico entre `src/main/resources` e `build/resources/main`, 0 diferenças**. `python scripts/validate_fict_geometry.py` → 24 geometrias verificadas, 0 alertas. O validador geral encontra uma referência antiga a `block/_vines` fora deste conjunto; não afeta os blocos revisados.

## Limitações

- **Não há confirmação visual dentro do Minecraft**. É necessário testar a repetição real das texturas, bioma sob iluminação dinâmica, render type do bloco e variação aleatória de `blockstate` no jogo.
- **Não é reprodução pixel a pixel de MCD2**; a identidade cromática e materiais foram estudados, e a arte foi feita do zero.
- O erro antigo de modelo `models/item/_vines.json` referenciando `thefict:block/_vines` **não foi causado por este passe** e foi preservado para o Codex conferir. Não editar sem verificar o gerador de modelos.
- Os assets de minérios e ferramentas `sift_gold` não foram modificados nesta revisão.

**Pronto para o Codex:** as mudanças são totalmente data-driven sob `src/main/resources/assets/thefict`, sem Java novo.
