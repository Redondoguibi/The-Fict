# The Fict — importação DIRETA das texturas do MCD2 disponibilizadas pelo criador

**Data:** 11/11/2026  
**Projeto:** Minecraft Java 1.21.1 / NeoForge 21.1.x · `thefict`  
**Tipo de operação:** copiar **exatamente os pixels originais** (recortes 16×16) da pasta local `Dungeons (autorizado)/Environment` para `assets/thefict/textures/block`. **Não são reconstruções autorais nem inspirações/recolorações.**

## Resultado efetivamente instalado

- **39 PNGs instalados**, associados a **19 IDs de textura** correspondentes a blocos registrados ou a faces desses blocos.
- Inclui os originais para as **variações de modelo existentes**, quando aplicável. Quando o atlas não tem várias versões reconhecíveis do mesmo material, as três variações usam o mesmo recorte do jogo; **nunca** ficam misturadas texturas procedurais das tentativas antigas.
- **Nenhum Java alterado**; os IDs e nomes existentes permanecem.
- O script valida **igualdade binária de pixels RGBA**, 16×16, entre cada PNG instalado e sua região exata do atlas original. Não há reamostragem ou alteração de cor.
- Todos os 39 PNGs anteriores foram preservados em backup.

### Mapeamentos utilizados

**Humbler Huskland / CarapaceA1**
- `huskland_blue_stone` → `T_CarapaceBoulder.png`, setor azul 0,16–16,32.
- `huskland_sand` → mesmo atlas, areia 16,0–32,16.
- `huskland_fossil` → `Carapaces01.png`, fragmentos mineralizados 0,16–16,32.
- `huskland_husk_bone` → `Carapaces01.png`, material mineral/ossificado 0,0–16,16 (correspondência estilística provável, não identificada por nome no arquivo).
- `huskland_orange_stone`, `huskland_red_stone` → rocha coral rosada de `T_CarapaceBoulder.png`, células x32–64/y0–48.
- `coral_soil` → rocha coral de `T_CarapaceBoulder.png`.

**Singer's Meadow / WellspringPlains**
- `meadow_teal_grass`, `meadow_teal_grass_side` → células de vegetação turquesa e transição para solo de `T_MeadowAtlas.png`.
- `meadow_pink_soil` → células de solo rosa do mesmo atlas.
- `meadow_red_sculk`, `meadow_red_sculk_side` → células de sculk/terreno vermelho do mesmo atlas.
- `meadow_coral_ground`, `meadow_ochre_stone`, `healthy_sculk` → células do mesmo atlas; `meadow_ochre_stone` é uma correspondência aproximada de material da região.
- `meadow_blue_log`, `meadow_blue_foliage` → `T_TreeAtlas_Wellspring.png` com UV de casca e folhagem, incluindo transparência original das folhas.

**Lullaby Hills / MeadowsA2**
- `lullaby_cliff_rock` → material cinza-azulado de `T_MA2_fallingblocksAtlas.png`.
- `lullaby_hill_rock` → `T_MeadowA2_BGTex.png` 16×16 original, rocha/fundo malva-cinza da fase.

**Importante:** os nomes dos atlas e suas células são evidências diretas da origem dos pixels. Isso **não comprova que todos os blocos do Minecraft Java correspondam exatamente aos mesmos elementos da fase**. As associações marcadas `stage_source_probable` no manifesto precisam de revisão visual dentro do cliente.

## Por que ainda existem blocos não substituídos?

O projeto tinha **136 arquivos de blockstate JSON** no momento da auditoria. **19 IDs de recursos foram mapeados** a recortes do jogo e **117 blockstates não possuem correspondência segura identificada** na pasta autorizada. Algumas texturas copiadas são faces de blocos registrados, e não blocos registrados isolados; portanto, não interpretar essa contagem como 19 registros Java independentes.

As principais razões:
1. O MCD2 usa **atlas UV 32/64/128/256+ pixels associados a meshes `.glb`**, não PNGs Minecraft 16×16 prontos. Copiar a imagem inteira para uma face Minecraft quebraria o UV, e selecionar célula aleatória criaria erro visual.
2. Alguns materiais têm **meshes de folhagem ou modelos próprios**; não são equivalentes a um `cube_all`.
3. Existem **blocos originários de Mielon's e recursos próprios do The Fict** que não possuem textura específica conhecida no jogo original (`sift_gold_*`, derivados de siftslate, vários itens de madeira, variantes e materiais).
4. Em Lullaby Hills, as capturas mostram grama verde, mas a extração local de `MeadowsA2` oferece **folhagens recortadas** e rocha de cenário, não um PNG 16×16 confirmado de piso verde. Não substituí `lullaby_green_grass` por uma planta violeta do atlas só para aumentar o número.

**Os blockstates e PNGs sem fonte original correspondente foram preservados**, sem alteração. Lista completa, um ID por linha:
`docs/assets_mcd2_exact_coverage.csv`.

## Arquivos criados no projeto

- `scripts/import_mcd2_original_authorized_blocks.py`: comando `--audit` para conferir e preparar recortes sem instalar; `--install` para copiar os pixels originais e criar backup.
- `scripts/validate_mcd2_original_direct_import.py`: validação de igualdade RGBA, arquivos, modelos de variantes quando existentes e hashes de fonte/destino.
- `docs/assets_mcd2_exact_import.csv`: cada PNG, sua fonte, origem, coordenadas UV, hashes SHA-256, e indicador de confiança da associação.
- `docs/assets_mcd2_exact_coverage.csv`: os 136 blockstates, com status de mapeamento e pendências.
- `docs/assets_mcd2_exact_validation.csv`: eventuais problemas do validador.
- `docs/asset_previews/mcd2_exact_import_map.png`: visualização dos 19 recortes **reais do MCD2**, exatamente como instalados.
- `docs/asset_backups/pre_mcd2_exact_authorized_import/`: **39 arquivos antigos**.
- `docs/asset_previews/mcd2_exact_staging/`: arquivos da extração, sem modificar a origem.

## Direito de uso e distribuição

A pasta `Dungeons (autorizado)` foi disponibilizada pelo criador para o trabalho **local**. O nome da pasta **não estabelece automaticamente uma licença MIT** para as imagens originais do MCD2, cuja titularidade e termos de redistribuição devem ser verificados separadamente.

**ATENÇÃO PARA RELEASE PÚBLICO:** as imagens copiadas são **pixels originais do Minecraft Dungeons II**, não artes de The Fict. **Não publicar o JAR com essas texturas como se fossem MIT** sem confirmar a permissão de distribuição aplicável. O arquivo `docs/assets_mcd2_exact_import.csv` permite identificá-las e separar o que é próprio de terceiros.

## Validação e limites

- `python scripts/validate_mcd2_original_direct_import.py`: **39 PNGs; 39 correspondências exatas; 0 falhas**.
- `gradlew.bat --offline processResources --console plain --no-daemon` → **BUILD SUCCESSFUL em 8 s**.
- `python scripts/validate_processed_resources.py` → **1.083 recursos empacotados, SHA-256 correspondente aos arquivos-fonte, zero diferenças**.
- `python scripts/validate_fict_assets.py` → **1.083 assets conferidos, 1 problema antigo fora desta importação:** `models/item/_vines.json` referencia `thefict:block/_vines` que não existe.
- Das 39 cópias, **27 são de grupos com material visualmente identificável e 12 de grupos em que o atlas é claramente do MCD2, mas a associação ao nome de bloco específico ainda é provável, não comprovada**. Consultar a coluna `confidence` no manifesto antes de publicar.
- **Ainda não foi aberto o cliente Minecraft** para verificar o UV e o resultado in-game. Não houve alteração de código Java nem no mundo.
