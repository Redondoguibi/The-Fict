# The Fict — conclusão dos 11 recursos faltantes com pixels do MCD2 original

**Data da execução:** 13/11/2026  
**Ambiente:** Minecraft Java 1.21.1 / NeoForge, namespace `thefict`  
**Operação:** Corant Bridge, editando diretamente `C:\Criando Mods\mod\The Fict`. **Java não alterado.**

## Resultado instalado

Os **11 recursos** que estavam faltando na comparação da última importação receberam agora pixels provenientes dos arquivos presentes na pasta fornecida pelo usuário, `Dungeons (autorizado)`. A tarefa também envolve as duas texturas de face lateral e as variações dos modelos:

- **11 blocos/plantas-base** substituídos.
- **20 variantes de textura e 6 arquivos de laterais de grama**, num total de **37 PNGs 16×16** substituídos diretamente.
- **8 arquivos-fonte de MCD2** serviram como origem (não inclui os que já tinham sido importados no passe anterior).
- Cada PNG foi testado por **identidade de bytes RGBA com o recorte específico da fonte**: não existe síntese nem recoloração nesses 37 arquivos.
- Backups de todos os 37 PNGs anteriores foram preservados. Nenhum modelo/blockstate/Java foi refeito neste passe.

## Mapeamento exato dos 11

| Recurso registrado | Fonte de pixels MCD2 | Grau de correspondência |
|---|---|---|
| `huskland_blue_stone_cracked` | `CarapaceA1/.../T_CarapaceBoulder.png` | Material correlato de Carapace: célula azul + veio pálido |
| `huskland_sediment` | `CarapaceA1/.../T_CarapaceBoulder.png` | Material correlato de Carapace: sedimento rosa/azul |
| `lullaby_green_grass` | `LushT1/.../T_LushBoulder.png` | **Proxy original**: grama verde de outra região; não confirmada como a grama do Lullaby |
| `lullaby_luminous_stone` | `Enemies.../Monstrosities/Sculk/T_Monstrosity_Sculk.png` | **Proxy original**: mineral brilhante de uma criatura, não pedra canônica identificada |
| `lullaby_moss` | `PeaksA1/.../T_PeaksA1_Moss_D.png` | Musgo original do MCD2, mas **de outra região** |
| `lullaby_pale_stone` | `ForestA1/.../T_Stone_FA1.png` | Pedra clara original do MCD2, mas **de outra região** |
| `lullaby_pink_grass` | `MeadowsA2/.../T_MeadowA2_BGTex.png` | **Proxy original**: rocha/cenário malva de Lullaby; não confirmado como grama |
| `lullaby_sculk` | `Enemies.../Monstrosities/Sculk/T_Monstrosity_Sculk.png` | **Proxy original**: superfície de criatura de sculk; não confirmou a UV do bloco |
| `lullaby_sculk_vein` | `Enemies.../Monstrosities/Sculk/T_Monstrosity_Sculk.png` | **Proxy original**: áreas com fragmentos ciano, não comprovadamente sculk do terreno |
| `lullaby_soil` | `MeadowsA2/.../T_MA2_fallingblocksAtlas.png` | **Proxy original**: pedra/debris escuro do estágio, não solo canônico identificado |
| `lullaby_white_flower` | `MeadowsA2/.../T_MA2_Folaige.png` | Vegetação branca original de Lullaby; **espécie da flor não comprovada** |

**Texturas adicionais:** `lullaby_green_grass_side` usa setor de `T_LushBoulder.png`, e `lullaby_pink_grass_side` usa setor de `T_MA2_fallingblocksAtlas.png`. Ambas mantêm os nomes usados nos modelos `minecraft:block/cube_bottom_top`.

## Atenção: pixels originais ≠ associação canônica

Os 37 arquivos instalados têm **pixels realmente extraídos do MCD2**. Isso **não significa** que o jogo original tenha exatamente os blocos Java de nomes `lullaby_luminous_stone`, `lullaby_pink_grass`, `lullaby_sculk_vein` etc. A pasta original contém atlas específicos de modelos 3D, efeitos e inimigos, e não um inventário de tiles prontos para cada bloco inventado pelo The Fict.

Por isso, **os seis mapeamentos de Lullaby rotulados como proxy devem permanecer em revisão estética**. Eles foram substituídos para completar a cobertura de pixels originais solicitada, mas não serão declarados idênticos ao terreno do MCD2. As texturas do chão da dimensão ainda precisam de inspeção in-game.

## Rastreabilidade e restauração

- `scripts/complete_remaining11_original_mcd2_textures.py`: importação reprodutível com verificações de tamanho, transparência e dos modelos de grama. Usar `--audit` para preparar comparação; `--install` para sobrescrever com backup.
- `scripts/validate_mcd2_pending11_source_import.py`: compara cada PNG instalado pixel a pixel com o recorte de origem.
- `scripts/update_mcd2_direct_import_coverage.py`: atualiza o CSV de cobertura considerando este passe e a passagem anterior.
- `docs/assets_mcd2_pending11_exact_import.csv`: destino, arquivo original, posição `x,y,16,16`, SHA-256 da origem e do PNG instalado, confiança e observações.
- `docs/assets_mcd2_pending11_validation.csv`: alertas de validação.
- `docs/assets_mcd2_exact_coverage.csv`: cobertura revisada por blockstate.
- `docs/asset_previews/mcd2_pending11_original_import_review.png`: mosaico dos **pixels autênticos instalados**, para inspeção do criador.
- `docs/asset_backups/pre_mcd2_pending11_exact_import/`: todas as 37 texturas antigas e cópia do inventário de cobertura antigo.
- `docs/26_importacao_direta_texturas_mcd2.md`: importação anterior de 39 PNGs.

## QA e licença

O resultado das validações deve ser consultado abaixo. **O teste automático garante que o recorte não foi modificado, não que o material realmente corresponda ao bloco do jogo.**

Os arquivos permanecem **derivados diretamente de mídia original do MCD2**, e não passam a ser MIT pelo fato de o código do mod ter licença MIT. Antes de distribuir um JAR publicamente com esses PNGs, conferir a permissão de redistribuição pertinente. Os metadados permitem separá-los dos recursos de autoria própria.

## Validação executada nesta sessão

- `python scripts/validate_mcd2_pending11_source_import.py`: **11 recursos principais, 37 PNGs, 37 correspondências de pixels RGBA originais, 0 problemas**.
- `python scripts/validate_mcd2_original_direct_import.py`: **39 PNGs da importação anterior preservados e ainda exatos, 0 problemas**.
- `gradlew.bat --offline processResources --console plain --no-daemon`: **BUILD SUCCESSFUL**.
- `python scripts/validate_processed_resources.py`: **1.471 recursos verificados, 0 diferenças entre a fonte e o diretório de build**.
- Conferência dos 11 nomes antes pendentes: **0 sem PNG proveniente de um arquivo do MCD2**. Isso não altera os alertas de associação provisória a blocos específicos.
