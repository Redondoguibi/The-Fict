# Reconstrução dos blocos — Humbler Huskland e Lullaby Hills (11/11/2026)

**Projeto:** The Fict · Minecraft Java 1.21.1 / NeoForge · `thefict`  
**Estado:** arquivos de texturas e modelos instalados diretamente via Corant Bridge; **teste em execução dentro de Minecraft ainda não feito**.  
**Responsabilidade:** arte/recursos, sem alterar Java.

## Erro corrigido na pesquisa

- O MCD2 identifica **Humbler Huskland** também como **Carapace**. Referência local correspondente: `Dungeons (autorizado)/Environment/CarapaceA1/`.
- A identificação interna de **Lullaby Hills** é **`SW_Area_Meadow_A2`**, portanto a referência local correta é `Dungeons (autorizado)/Environment/MeadowsA2/`, complementada por imagens de gameplay.
- Antes, certas texturas de Lullaby tinham sido desenvolvidas a partir de referências genéricas de *LushT1* ou de imagens de outros ambientes: **não representam adequadamente a região**.

### Atlas e recursos do próprio MCD2 examinados

Apenas para **pesquisa visual**, sem copiar pixels brutos para `assets/thefict`:

- `CarapaceA1/Interactables/T_CarapaceBoulder.png`: pedra cinza-azulada (cor frequente **RGB 88/125/134**), areia bege (aproximadamente **RGB 239/211/173**) e rocha coral avermelhada (**RGB 178/73/85**).
- `CarapaceA1/Remnants/Carapaces01.png`: osso e mineral cinza-bege, com pixels frequentes na faixa **RGB 157/155/146**.
- `CarapaceA1/Nature/FoliageRedAtlas.png`: vegetação coral/rosa da zona seca.
- `MeadowsA2/Props/WarHall/Background/T_MeadowA2_BGTex.png`: rocha/fundo malva-acinzentado, frequente **RGB 96/89/104**.
- `MeadowsA2/Nature/Foliage/T_MA2_Folaige.png`: folhagem lavanda e violeta como **acento**, não substituto de toda a grama verde.
- `MeadowsA2/Nature/Foliage/T_MA2_YellowBush-ThornFlower.png`: formas vegetais e contornos orgânicos.
- `MeadowsA2/Interactables/FallingBlockMeshes/T_MA2_fallingblocksAtlas.png`: textura e volume de pedras.
- `MeadowsA2/Props/RavinesBG/T_RavBGAtlas.png`: distribuição de materiais e cores de fundo.

**Capturas e documentação públicas adicionais:**
- https://minecraft.wiki/w/Dungeons_II%3AHumbler_Huskland
- https://minecraft.wiki/w/Dungeons_II%3ALullaby_Hills
- https://mobalytics.gg/gamebase/guides/minecraft-dungeons-2-all-secret-talismans — captura do penhasco verde, pedra clara, flores brancas e cachoeira de Lullaby Hills.
- https://blockbench.net/wiki/guides/minecraft-style-guide/

O contato visual dos **atlas originais** foi criado **somente em `%TEMP%\thefict_carapace_meadowa2_original_atlases.jpg`**, fora dos arquivos distribuíveis.

## Recursos substituídos — cobertura completa dos IDs atuais

**21 texturas-base** refeitas em `src/main/resources/assets/thefict/textures/block/`:

### Humbler Huskland — 8 arquivos
`huskland_blue_stone`, `huskland_blue_stone_cracked`, `huskland_orange_stone`, `huskland_red_stone`, `huskland_sand`, `huskland_sediment`, `huskland_husk_bone`, `huskland_fossil`.

Direção: pedra azul-esverdeada do atlas *Carapace*, areia **bege clara**, rocha coral **vermelho-rosada** (não laranja genérico), osso mineralizado cinza-bege e pequenos fragmentos fósseis.

### Lullaby Hills — 13 arquivos
`lullaby_cliff_rock`, `lullaby_pale_stone`, `lullaby_hill_rock`, `lullaby_soil`, `lullaby_green_grass`, `lullaby_green_grass_side`, `lullaby_pink_grass`, `lullaby_pink_grass_side`, `lullaby_moss`, `lullaby_sculk`, `lullaby_sculk_vein`, `lullaby_luminous_stone`, `lullaby_white_flower`.

Direção: penhascos claros de aparência calcária, solo marrom-acinzentado, **gramado verde**, pequenas flores brancas, sculk escuro com fibras ciano e **folhagem malva apenas como acento** conforme *MeadowA2*. Os arquivos nomeados `pink_grass` devem ser tratados como recursos alternativos, não como prova de que a grama principal do bioma é rosa.

## Variações para paredes/solos grandes

**61 PNGs de blocos** envolvidos na reconstrução: 21 arquivos-base + 40 variações, todas 16×16 PNG. Mantivemos 10 variantes que já existiam sob os mesmos caminhos e foram redesenhadas. Criamos **30 alternativas novas**, **26 modelos JSON novos** e atualizamos **13 blockstates** adicionais para escolher entre 3 modelos (peso padrão igual).

Assim, **18 blockstates** no conjunto total possuem três alternativas visuais. As alternativas não reutilizam recortes dos atlas do jogo; são ajustes originais de detalhes e distribuição de pixels.

### Modelos de topo/lateral/base

`lullaby_green_grass` e `lullaby_pink_grass` usam `minecraft:block/cube_bottom_top` nos modelos-base e nas duas variantes:
- topo: textura de grama correspondente;
- lateral: textura `*_grass_side` correspondente;
- base: `lullaby_soil`.

Isso corrige o uso incorreto de `cube_all` no caso da grama malva.

## QA e rastreabilidade

- `docs/assets_huskland_lullaby_rebuild_manifest.csv`: SHA-256 antes/depois dos 61 PNGs.
- `docs/assets_huskland_lullaby_model_variations.csv`: 30 alternativas novas e seus modelos.
- `docs/assets_huskland_lullaby_qa_report.csv`: problemas encontrados no validador dedicado.
- `docs/asset_previews/huskland_lullaby_mcd2_rebuild_compare.jpg`: antes/depois e repetição 3×3 usando PNGs reais do mod.
- `docs/asset_backups/pre_mcd2_huskland_lullaby_rebuild/`: texturas anteriores.
- `docs/asset_backups/pre_mcd2_huskland_lullaby_variants/`: modelos e blockstates anteriores.
- Scripts: `scripts/rebuild_huskland_lullaby_mcd2.py`, `scripts/create_huskland_lullaby_pattern_variations.py` (instalação inicial de modelos, **não executar novamente se já instalados**), `scripts/validate_huskland_lullaby_rebuild.py`.

Validação específica: `python scripts/validate_huskland_lullaby_rebuild.py` → **61 PNG, 30 variantes novas, 18 blockstates e zero erros**.

## Direitos, escopo e limites reais

- Todas as texturas instaladas nesta revisão são **reconstruções originais inspiradas nas referências locais e públicas**, não imagens brutas de MCD2. A pasta `Dungeons (autorizado)` foi preservada e nenhum atlas original foi distribuído.
- Blocos novos/estruturas do MCD2 não foram adicionados automaticamente: o The Fict mantém as decisões do criador sobre biomas, cavernas, portais e ausência de ravinas.
- **O resultado é um novo conjunto de assets válido, não uma cópia pixel a pixel do jogo**. Ainda falta avaliação estética dos blocos no cliente Minecraft com iluminação real. O Codex permanece responsável pelos registros Java e pela geração efetiva do bioma.
- O erro antigo em `models/item/_vines.json` referenciando `thefict:block/_vines` é **externo a esta revisão**. Não deve ser atribuído aos modelos novos.

## Empacotamento

**Build executado:** `gradlew.bat --offline processResources --console plain --no-daemon` → **BUILD SUCCESSFUL em 11 s**. `python scripts/validate_processed_resources.py` → **1.063 recursos processados, 1.063 hashes correspondentes e 0 diferenças**. `python scripts/validate_huskland_lullaby_rebuild.py` → **61 PNG, 30 variações novas, 18 blockstates com 3 modelos e 0 erros**. `python scripts/validate_fict_geometry.py` → **24 geometrias e 0 alertas**. O validador genérico ainda relata a referência antiga de `_vines.json`, não pertencente a estes biomas.
