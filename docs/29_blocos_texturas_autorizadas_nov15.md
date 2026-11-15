# Revisão de texturas do The Sift — 15/11/2026

## Objetivo
Evitar as manchas geométricas e materiais genéricos que não combinam com a
linguagem de Minecraft Dungeons II. Alterar **somente** blocos com referência
local do material reconhecível. Os assets de `Dungeons (autorizado)/`
foram fornecidos e autorizados pelo usuário para utilização no projeto.

## Correções instaladas
- **Humbler Huskland / Carapace:** pedra azulada, pedra fraturada, rocha coral,
  rocha avermelhada, areia clara, fósseis e ossos; cores e padrões derivados
  das texturas presentes em `Environment/CarapaceA1/`. A rocha salmão recebe
  elementos cromáticos do atlas Wellspring. Preservado o sedimento anterior,
  que conserva o encontro entre o azul e o vermelho do bioma.
- **Lullaby Hills / MeadowsA2:** penhascos e rochas das malhas de queda do
  atlas `Environment/MeadowsA2/Interactables/FallingBlockMeshes/`. A grama
  verde usa padrões vegetais do mesmo jogo e novas laterais de solo.
  Texturas de musgo, solo, pedra pálida e grama roxa com identidade já
  estabelecida foram preservadas para não inserir cores indevidas de Lush.
- **Singer's Meadow / Wellspring:** revisada a lateral da grama turquesa com
  transição para o solo salmão existente no próprio atlas `T_MeadowAtlas.png`.

O script reproduzível `scripts/rework_sift_terrain_from_authorized.py`
cobre 35 PNGs, entre bases e variantes. **26 desses PNGs mudaram efetivamente
nos pixels** em comparação com o backup do início do passe. Não confundir
contagem de arquivos processados com blocos novos.

## Fonte, reversão e QA
- Fonte de cada PNG e SHA-256 original/atual:
  `docs/assets_nov15_authorized_terrain_provenance.csv`.
- Originais preservados em:
  `docs/asset_backups/pre_nov15_authorized_terrain/textures/block/`.
- Prévias:
  `docs/asset_previews/nov15_{huskland,lullaby,meadow}_before_after.jpg`.
- Validador deste passe:
  `python scripts/validate_nov15_authorized_terrain.py`.
- Validador anterior de 61 PNGs adaptado para a base ativa
  `docs/assets_nov15_huskland_lullaby_active_sha256.csv`,
  sem apagar o manifesto histórico de 11/11.

## Verificação
- Validador específico: 35 recursos, 0 problemas.
- Validador de 61 PNGs de Huskland/Lullaby: 18 blockstates ponderados e 0 erros.
- Gradle `processResources --offline`: **BUILD SUCCESSFUL**.
- `validate_processed_resources.py`: **1.551 correspondências, 0 problemas**.

## Limites
- Não houve teste visual rodando Minecraft nesta sessão.
- Os recortes são **assets reais da biblioteca autorizada**, mas as atribuições
  de tile para cada face do mod ainda são uma adaptação. **Não afirmar que
  cada bloco tem correspondência 1:1 com uma textura nativa de terreno de
  MCD2** sem identificar o atlas/material exato.
- Não sobrescrever indiscriminadamente sculk raro, materiais luminosos,
  madeira, flores e demais recursos sem uma origem equivalente confiável.
