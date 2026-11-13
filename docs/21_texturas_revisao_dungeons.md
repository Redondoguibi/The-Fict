# The Fict — revisão visual com referências de Minecraft Dungeons II

**Data:** 11/11/2026  
**Responsável por assets:** ChatGPT + Minecraft Mod Architect  
**Versão do projeto:** Minecraft Java 1.21.1 · NeoForge 21.1.x  
**Escopo:** apenas textura e documentação técnica; **nenhuma classe Java alterada**.

## Referências pesquisadas

**Pasta do usuário:** `Dungeons (autorizado)/` — 7.988 arquivos, incluindo 971 PNG, 2.875 modelos GLB e 4.135 OGG. Usados apenas para estudo de forma, cores e padrões. O contato visual combinado de imagens do jogo fica no `%TEMP%` do computador e **não é distribuído com o mod**.

Os principais arquivos estudados foram:
- `Friendlies (texturas talvez)/NPCs/Singer/T_Singer.png`
- `Friendlies (texturas talvez)/CaretakerGolem/T_caretakerGolem.png`
- `Friendlies (texturas talvez)/PogoFrog/T_Wobble.png`
- `Friendlies (texturas talvez)/Puke/T_Prickle.png`
- `Friendlies (texturas talvez)/JellyBunny/Variants/T_JellyBunny_Carapace.png`
- `Enemies (texturas talvez)/Wellspring_Melee/T_Wellspring_Melee.png`
- `Enemies (texturas talvez)/WellspringRangedFella/T_Wellspring_Ranged.png`
- `Enemies (texturas talvez)/Sentinels/Sentinels_Packed/T_Sentinels_Packed.png`
- `Blocos (bem soterrados e escondidos)/WellspringPlains/Interactables/WSP_RoadBlockers/T_MeadowAtlas.png`
- `Blocos (bem soterrados e escondidos)/WellspringPlains/Nature/Meshes/Trees/T_TreeAtlas_Wellspring.png`
- `Blocos (bem soterrados e escondidos)/WellspringPlains/Nature/Foliage/Grass/T_FoliageGrass_Wellspring.png`
- `Blocos (bem soterrados e escondidos)/CarapaceA1/` — referências cromáticas e materiais.

**Referências externas:**
- https://wikily.gg/minecraft-dungeons-2/mobs — listagem e regiões de 50 mobs e 10 bosses, com filtro de 39 entradas de The Sift (não se confunde com lista de criaturas aprovadas para o mod)
- https://minecraft.wiki/w/Dungeons_II%3ASinger%27s_Meadow — sculk avermelhado, capim turquesa, árvores azuis e flores
- https://minecraft.wiki/w/Dungeons_II%3AWobble — Wobble azulado e vermelho; variante externa ao escopo atual não adicionada
- https://minecraft.wiki/w/Dungeons_II%3APrickle — Prickle roxo e suas vinhas
- https://minecraft.wiki/w/Dungeons_II%3ASinger

## O que foi realmente alterado

**54 texturas PNG preexistentes** foram **substituídas** no projeto. Nenhuma nova criatura foi adicionada:

1. **10 skins UV originais**: `wobble`, `prickle`, `lootkin`, `sentinel`, `sprout`, `bloombud`, `fusefly`, `hurler`, `roamroot`, `tuner`. Recriei 366 faces correspondentes aos modelos GeoLib atuais, cada uma com 2–5 tons, sombras conforme a face, padrões ligados ao material e focos faciais; não há ruído RGB aleatório.
2. **31 blocos** próprios: variantes de pedra, sculk, solo, tronco, folhagem e camadas de gramado dos três biomas; pedra de reação de Ichor. Troquei manchas arbitrárias por grupos de pixels conectados, rachaduras, fibras de madeira, veios de sculk e superfícies mineralizadas.
3. **13 sprites recortados de flora** (16×16 PNG com transparência): gramíneas, flores coloridas, vinhas suspensas, coral, fungos, brotos de sculk e juncos, com silhuetas legíveis.

Não mexi nas texturas do Mielon's que já estavam melhores, nem nas recolorações anteriores de `sift_gold`. Também **não importei imagens ou áudio originais do MCD2 para os assets distribuídos**.

### Identificadores, tamanho e localização

- Todas as 54 alterações preservam os IDs, caminhos e dimensões originais em `src/main/resources/assets/thefict/textures/`.
- As 10 skins GeoLib continuam com as dimensões dos atlas originais (em geral 64×64).
- Blocos e flora são 16×16; blocos opacos e flora com alpha recortado.
- Os modelos `geo/`, animações e dados Java **não foram alterados**.

## Backup e reprodução

- Skins anteriores: `docs/asset_backups/pre_dungeons_visual_pass/`
- Blocos anteriores: `docs/asset_backups/pre_dungeons_material_pass/`
- Flora anterior: `docs/asset_backups/pre_dungeons_flora_pass/`
- Scripts autorais finais:
  - `scripts/research_texture_upgrade_mobs.py`
  - `scripts/research_texture_upgrade_materials.py`
  - `scripts/research_texture_upgrade_flora.py`

**Não rerodar** `refine_sift_materials.py` e `refine_sift_flora.py` após este passe: são scripts antigos que podem substituir as texturas novas por variantes inferiores. Usar os três scripts `research_texture_upgrade_*.py` em caso de reconstrução.

## Garantias técnicas e limitações

- `python scripts/validate_dungeons_texture_pass.py` → **54 texturas, 0 erros** em PNG, tamanho, alpha e faces UV.
- `python scripts/validate_fict_geometry.py` → **23 geometrias, 0 alertas** automáticos.
- `./gradlew.bat --offline processResources --console plain --no-daemon` → **BUILD SUCCESSFUL**.
- `python scripts/validate_processed_resources.py` → **976 arquivos de resources processados, todos com SHA-256 idêntico aos arquivos-fonte; 0 diferenças**.
- Os modelos 3D **não foram reavaliados esteticamente dentro do Minecraft**. Uma textura UV melhor não conserta proporção/geometria incorreta do modelo.
- **Não declarei equivalência 1:1 com MCD2**. A arte foi pintada do zero com pesquisa local, respeitando direitos e o escopo do The Fict.
- Um erro de referência existente em `models/item/_vines.json` → `thefict:block/_vines` foi detectado durante o QA global; trata-se de arquivo fora deste passe e **não foi alterado**, para evitar conflito com trabalho Java/geração de recursos pelo Codex. Validar essa geração à parte.

## Entrega ao Codex

- Manter renderização do `thefict` usando os 54 PNGs substituídos.
- Confirmar se as skins do mob carregam no renderer e se as 31 texturas de terreno aparecem nos blocos registrados.
- Validar recorte de alpha/transparência e as faces 3D no cliente.
- Conferir que os nomes de criaturas aprovadas continuam conforme `docs/14_decisoes_confirmadas.md`.
- Para publicar o mod MIT, manter os recursos locais brutos do MCD2 fora da distribuição. A pasta `Dungeons (autorizado)` é somente fonte de pesquisa do usuário.

**Estado:** arte criada e integrada aos arquivos de recursos do mod; validação estrutural feita; **não houve teste in-game nem aprovação final de fidelidade visual**.
