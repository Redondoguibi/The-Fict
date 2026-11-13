# The Fict — Piloto de cinco texturas pintadas individualmente

**Data:** 11/11/2026  
**Status:** instalado diretamente via Corant Bridge; não houve teste visual dentro do Minecraft.  
**Responsabilidade:** assets. Nenhum Java alterado.

## O objetivo desta tentativa

Trabalhar SOMENTE com cinco IDs de bloco, para o criador julgar se a direção artística finalmente se aproxima do MCD2. As tentativas anteriores mostravam manchas geométricas repetidas, cores erradas e excesso de pequenos pontos.

Desta vez, cada arte foi desenhada em **grade explícita de 16 linhas × 16 pixels**, com uma paleta e pequenas correções próprias para aquele material. **Não** foi gerado ruído aleatório; não existe função compartilhada que desenhe a mesma pedra para tudo; os blocos não são recolorações de um mesmo padrão.

## Os cinco blocos

| Resource ID | Referência visual pesquisada | Decisão de arte |
| --- | --- | --- |
| `huskland_blue_stone` | MCD2 local: `Environment/CarapaceA1/Interactables/T_CarapaceBoulder.png`, setor azul-esverdeado | Rocha azul suavemente estratificada, baixo contraste, fragmentos menores; abandonados os grandes quadrados azul-claro |
| `huskland_sand` | Mesmo atlas, setor areia | Bege arenoso claro, marcas de dunas curtas e difusas; abandonar o forte contraste entre listras |
| `huskland_fossil` | MCD2 local: `Environment/CarapaceA1/Remnants/Carapaces01.png` | Calcário cinza-bege com fragmento fossilizado levemente elevado; não confundir osso com pedra azul |
| `lullaby_cliff_rock` | Captura real de Lullaby Hills com penhascos e cascata (Mobalytics) + fundo local `Environment/MeadowsA2/Props/WarHall/Background/T_MeadowA2_BGTex.png` | Penhasco cinza-azulado discreto; sem manchas enormes e brilhantes |
| `lullaby_green_grass` | Mesma captura real: patamares verdes e flores brancas | Folhas curtas intercaladas, verdes naturais, pouco ruído; refiz também sua textura lateral para casar com o topo |

**Screenshot de Lullaby Hills para conferência:** https://mobalytics.gg/gamebase/guides/minecraft-dungeons-2-all-secret-talismans  
**Resumo geográfico de Carapace:** https://minecraft.wiki/w/Dungeons_II%3AHumbler_Huskland  
**Pipeline de pixel art:** https://blockbench.net/wiki/guides/minecraft-style-guide/

A captura e os atlas originais não são copiados para a pasta distribuível. O contato ampliado de referência fica somente no TEMP do computador local.

## Arquivos de fato alterados

Todos estão em `src/main/resources/assets/thefict/textures/block/`:

- **5 PNGs-base** de 16×16.
- **10 PNGs alternativos** (`_variation_1` e `_variation_2`) para que os blockstates ponderados já existentes não alternem entre a arte nova e a arte antiga.
- **3 PNGs do lado do bloco** `lullaby_green_grass_side` (base + duas alternativas), refeitos para combinar com o gramado superior.

Total: **18 PNGs substituídos**. IDs de blocos, modelos, blockstates e Java foram preservados.

## Antes e depois

**Prévia para avaliação:**

`docs/asset_previews/piloto_5_blocos_referencia_mcd2_antes_depois.png`

Cada linha mostra **antes | piloto | mosaico anterior 3×3 | mosaico do piloto 3×3**, todos usando pixels reais dos arquivos do mod, com ampliação nearest-neighbor.

**Os backups anteriores estão em:**

`docs/asset_backups/pre_piloto_5_mcd2/`

O código de pintura, que descreve cada pixel de cada bloco, está em:

`scripts/pilot_5_blocktextures_handpainted.py`

Auditoria SHA por PNG:

`docs/assets_pilot_5_blocks.csv`

## Validação

`python scripts/validate_pilot_5_blocks.py` → **5 IDs, 18 PNGs verificados, zero erros**.

Também foram conferidos os blockstates com três modelos e os mapas de topo/lateral/base do `lullaby_green_grass`.

**Processamento executado:** `.\\gradlew.bat --offline processResources --console plain --no-daemon` → **BUILD SUCCESSFUL**. `python scripts/validate_processed_resources.py` → **1.083 recursos com SHA-256 correspondente entre origem e build; zero problemas**. Foram preservados os trabalhos de outros agentes e as versões anteriores das 18 texturas em backup.

## O que não vou afirmar

Este é um **piloto de arte original baseado em observação**, não uma cópia perfeita de pixels do MCD2. A fidelidade precisa ser julgada pelo criador. O resultado do QA técnico não equivale a aprovação estética nem comprova fidelidade dentro do Minecraft.

Se o visual destes cinco ainda não for satisfatório, não ampliaremos esta técnica para o resto do mod. A Opção B permanece disponível como alternativa de fluxo de assets, com direitos de distribuição avaliados separadamente.
