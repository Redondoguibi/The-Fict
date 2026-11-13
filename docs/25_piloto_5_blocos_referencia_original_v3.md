> **HISTÓRICO / SUBSTITUÍDO:** Este piloto autoral foi parcialmente substituído pela importação direta das texturas originais do MCD2, documentada em `docs/26_importacao_direta_texturas_mcd2.md`. Não executar novamente os scripts deste piloto sem antes restaurar o backup apropriado; eles sobrescreveriam as texturas originais recém-importadas.

# The Fict — piloto de 5 blocos v3 guiado pelo MCD2 ORIGINAL

**Data:** 11/11/2026  
**Alvo:** Minecraft Java 1.21.1 / NeoForge · `thefict`  
**Responsável:** ChatGPT com as skills `minecraft-mod-architect/references-mandatory`, `minecraft-texture-engineering` e `blockbench-art-pipeline`.  
**Estado:** os PNGs estão instalados em `src/main/resources/assets/thefict/textures/block/`. Não houve teste in-game.

## Correção do método

Neste piloto a arte foi reconstruída **sem usar um único pixel dos blocos anteriores como molde**, nem recolorir os padrões antigos. Cada uma das cinco texturas recebeu um processo específico derivado da **aparência do jogo original**:

| Textura | Referência direta | O que foi corrigido |
|---|---|---|
| `huskland_blue_stone` | `Dungeons (autorizado)/Environment/CarapaceA1/Interactables/T_CarapaceBoulder.png`, setor 0:16 × 16:32 | Pedra azul com contraste e variação medidos no jogo, fissuras muito discretas. Média de cor MCD2 `RGB 89.5/124.0/133.0`; nova média `RGB 89.1/124.0/133.1` |
| `huskland_sand` | Mesmo atlas, setor 16:32 × 0:16 | Areia bege muito suave, poucos minerais acinzentados e bandas sutis; a nova média RGB difere cerca de 1 unidade por canal da referência |
| `huskland_fossil` | `Dungeons (autorizado)/Environment/CarapaceA1/Remnants/Carapaces01.png`, setor 0:16 × 16:32 | Substrato calcário cinza-bege com fragmentos fossilizados irregulares, sem linhas de osso artificialmente contínuas |
| `lullaby_cliff_rock` | Captura do jogo em `https://cdn.mobalytics.gg/uploads/images/gamebase/20261001132716_1-ab00ac8e-d351-43ea-9c54-68fb7d71164e.jpg`, penhascos de Lullaby Hills; `Environment/MeadowsA2/Props/WarHall/Background/T_MeadowA2_BGTex.png` como contexto | Penhasco cinza-azulado, discreta estratificação vertical em 16×16, sem padrões geométricos brilhantes |
| `lullaby_green_grass` | Mesma captura de Lullaby Hills, superfícies gramadas verdes com flores brancas | Grama verde de baixo contraste e folhas curtas, sem tufos circulares inventados |

**Importante:** as cores e a textura espacial foram *estudadas* diretamente nos materiais do MCD2; as posições e conexões de pixels instaladas são novas. Não foram colados ou inseridos recortes brutos dos atlas nos PNGs finais. A referência original está disponível localmente para conferência.

## Recursos realmente instalados

**18 PNGs 16×16 RGBA opacos:** 5 blocos-base, 10 variantes correspondentes às listas ponderadas de modelos em `blockstates/`, e 3 texturas laterais de grama de Lullaby.

A face lateral da grama foi refeita também: topo gramado fino, camada de solo marrom suave e pedra cinza-azulada no fundo, para acompanhar o relevo visto na captura de gameplay. Mantidos os três modelos existentes `minecraft:block/cube_bottom_top` e as referências aos PNGs corretos.

## Arquivos no projeto

- **Fonte/reprodução:** `scripts/mcd2_reference_5_tiles_v3.py`. Modo `--preview` cria novas amostras sem instalar; modo `--install` substitui os PNGs e faz backup.
- **Comparação com material MCD2 original:** `docs/asset_previews/piloto5_v3_mcd2_original_reference.png` (mostra cinco recortes/foto de referência, cinco tiles novos, três alternativas independentes e mosaicos 3×3).
- **Backup da tentativa anterior:** `docs/asset_backups/pre_piloto5_v3_mcd2/`.
- **Hash de cada recurso:** `docs/assets_piloto5_v3_manifest.csv`.
- **QA:** `scripts/validate_pilot5_mcd2_reference_v3.py`, saída `docs/assets_piloto5_v3_validation.csv`.

### Limites

Os arquivos são **novas texturas inspiradas no MCD2**, não cópias idênticas nem extrações redistribuídas. O confronto com as referências do jogo comprova a escolha do material e da cor, mas não prova equivalência 1:1 ou fidelidade em renderização real. O usuário avaliará esse piloto antes de qualquer expansão.

**Não rerodar** `scripts/pilot_5_blocktextures_handpainted.py`, `scripts/rebuild_huskland_lullaby_mcd2.py`, `scripts/refine_bad_sift_blocks_nov11.py`, nem scripts anteriores de refinamento para esses IDs: eles sobrescrevem o piloto v3. Não modificar Java nesta tarefa.

## Resultado dos testes desta instalação

- `python scripts/validate_pilot5_mcd2_reference_v3.py`: **5 blocos, 18 PNGs, 0 problemas**, incluindo modelos, variações ponderadas, faces superior/lateral/base da grama, hashes e backups.
- `.\\gradlew.bat --offline processResources --console plain --no-daemon`: **BUILD SUCCESSFUL**.
- `python scripts/validate_processed_resources.py`: **1.083 arquivos empacotados correspondentes aos arquivos da pasta-fonte, 0 diferenças**.
- Verificação geral anterior detectou **uma referência antiga quebrada em `models/item/_vines.json`**; não pertence ao piloto nem foi corrigida aqui.

**Aprovação estética:** pendente da avaliação visual do usuário; nenhum teste ao vivo no cliente Minecraft foi executado.
