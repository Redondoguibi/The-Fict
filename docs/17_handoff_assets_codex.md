# The Fict — Entrega de assets para integração pelo Codex

**Data:** 11/11/2026  
**Projeto:** Minecraft Java 1.21.1 · NeoForge 21.1.265 · `thefict`  
**Diretório de recursos:** `src/main/resources/assets/thefict/`

## Status verificável

O projeto contém **932 arquivos** em `assets/thefict`: **231 PNG**, **106 OGG**, **592 JSON** e **3 `.png.mcmeta`**.  
O catálogo está em `docs/assets_complete_provenance.csv`, com caminho, tamanho, SHA-256 e origem de **cada arquivo**.

- **24 conjuntos de nomes de entidade** possuem geometria, animação e textura; alguns nomes são variantes/projéteis.
- **23 modelos em `geo/`**, além dos modelos legados disponíveis em `geckolib/models/entity/`.
- **106 OGG** decodificados em verificação automática.
- **106 eventos de áudio** registrados em `sounds.json`, todos com legendas em `lang/en_us.json`.
- **Zero arquivos JSON inválidos, referências locais quebradas ou warnings automáticos de UV** nas verificações atuais.
- **Nenhuma classe Java** do mod foi alterada ao produzir os recursos.
- **Atenção:** validação estrutural e de decodificação **não comprova** compatibilidade funcional dos renderers nem fidelidade a MCD2; isso precisa ser avaliado com o Codex em execução no jogo.

## Procedência e direitos

| Proveniência | Quantidade | Observação |
|---|---:|---|
| Mielon's The Sift (MIT indicado) — NeoForge 1.21.1 | 523 | Modelos, blockstates, texturas |
| Mielon's snapshot público (MIT indicado) | 73 | Modelos, notas e portal |
| Reparação de dependências e animações do Mielon's | 29 | 26 referências reparadas + 3 mcmeta |
| Texturas/modelos/partículas originais do The Fict | 209 | 169 gerados + 30 de entidades + 4 da estátua + 6 sprites/definições de Trill |
| Áudios originais sintetizados | 96 | Sons originais *provisórios*, não os de MCD2 |
| `lang/en_us.json` | 1 | Traduções geradas sobre template |
| `sounds.json` | 1 | Misto: eventos do Mielon's e do The Fict |
| **Total** | **932** | Todos catalogados |

Fonte MIT: https://github.com/Arta48/Mielons-The-Sift (snapshot público); versão 2.0.2 para Minecraft 1.21.1 NeoForge: https://modrinth.com/mod/mielons-the-sift  
Licenças copiadas: `LICENSE` (The Fict MIT) e `src/main/resources/LICENSE_MIELON` (Mielon's MIT). Conferir origem de cada asset antes de publicar. Recursos creditados diretamente a MCD2 ou outros músicos/artistas **não foram intencionalmente importados**.

**Não confundir:** os recursos Mielon's são interpretações criativas e nossos recursos gerados são **rascunhos editáveis**, não arquivos exatos do MCD2. Não afirmar cópia fiel antes de revisão visual/sonora dentro do jogo. Texturas e áudios extraídos de MCD2 exigiriam direito de redistribuição apropriado.

## Portal — quadros adicionais

Foram importados **16 PNG adicionais** em `textures/entity/rift/` (`overworld_1`–`overworld_8` e `sift_1`–`sift_8`) apenas como **alternativas visuais de portal**. Não indicam permissão para acrescentar rifts independentes ou novas estruturas. Fonte/atribuição em `docs/assets_mielon_portal_frames.csv`.

## Diretórios, formatos e integração

- `textures/block/`: blocos do Mielon's e variantes originais para os três biomas, Ichor, minério ainda não nomeado e estátua de Echo Golem.
- `textures/item/`: sprites/ícones de itens e ferramentas de rascunho do minério; o nome é temporariamente `sift_gold`.
- `textures/entity/`: skins fornecidas sob licença MIT indicada e skins originais rascunhadas.
- `textures/models/armor/`: texturas *provisórias* de camadas de equipamento.
- `geo/`, `animations/`: geometrias/animações para entidades no padrão GeckoLib (fonte 1.21.1 e novos modelos).
- `geckolib/`: recurso legado de snapshot; **não registrar duas versões do mesmo mob**. Preferir `geo/` e `animations/` compatíveis com 1.21.1 quando houver.
- `models/block/`, `models/item/`, `blockstates/`: modelos e estados (somente assets: registrar itens/blocos por código é do Codex).
- `particles/` e `textures/particle/`: definições e sprites.
- `sounds/`, `sounds.json`: 10 efeitos de nota/portal importados + 96 áudios originais sintetizados.
- `textures/environment/`: três imagens de referência de atmosfera; **não são skyboxes funcionais** sem renderer.
- `lang/en_us.json`: apenas inglês, conforme decidido pelo criador.

## Relação com funcionalidades aprovadas

1. **Singer:** geometria/skin/animação importadas, áudio gerado somente como marcador provisório; som fiel ainda carece de direitos ou recriação/revisão aprovada.
2. **Echo Golem:** geometria/skin/animação importadas, `echo_golem_statue` com textura, blockstate e modelo próprios; troca entidade↔bloco e Soul Block devem ser implementados pelo Codex.
3. **Fauna:** modelos de referência e rascunhos estão organizados; inventário `docs/assets_entity_coverage.csv`. **Hunter e Trapper**, bosses e mobs-chave não devem ser registrados.
4. **Portal da Ancient City:** modelos e texturas de sonorous/portal disponíveis; regras de notas em qualquer ordem e 6s são código do Codex.
5. **Ichor:** sprites animados `ichor_flow.png` e `ichor_still.png` com `.mcmeta`; física de fluido/balde/reação com água ou lava é trabalho do Codex.
6. **Três biomas:** texturas de apoio por região e de vegetação; **não garantem reprodução exata de cada bioma de MCD2**.
7. **Minério:** IDs de candidatos começam com `unidentified_sift` porque **nome canônico não confirmado**. São placeholders funcionais de arte, não decisão de nomenclatura oficial. Evitar inventar novo metal como parte do cânone.
8. **Áudios:** não são os sons de MCD2; foram sintetizados originalmente para a fase de teste, em `sounds/entity/...`, `sounds/ambient/...` e `sounds/music/...`.

## Refinamentos próprios e novas pesquisas (11/11/2026)

- **35 texturas de blocos refeitas**, e **13 sprites de vegetação refinados**, a partir de paletas gerais e elementos visuais observados em screenshots do MCD2. Não foram inseridos pixels de screenshots no projeto.
- **10 skins UV autorais refeitas** com faces de cubo, detalhes por parte do corpo e sombras, substituindo versões experimentais com ruído aleatório.
- **Sprout redesenhado** com corpo flutuante, cinco tentáculos e animação original; referência de comportamento na Minecraft Wiki.
- **Trill corrigido:** no jogo é partícula ambiental, não entidade. Há três partículas e um som ambiente; antigos recursos 3D fictícios foram removidos.
- **Três ambiências sonoras refinadas**, originais e **não correspondentes a faixas de MCD2**.
- Fontes e escolhas de paleta em `docs/18_visual_references.md` e `docs/assets_reference_color_palettes.csv`.
- Modelos e estados em `docs/assets_runtime_registry.json`, com registro reservado ao Codex.
- **Prévias construídas a partir das texturas realmente instaladas** em `docs/asset_previews/`.
- Outros projetos consultados: Wellspring (*All Rights Reserved*) e Otherside (licença não confirmada); **nenhum asset desses projetos foi copiado**.

## Empacotamento de recursos

Os **932 arquivos em `build/resources/main/assets/thefict/` foram comparados por SHA-256**, um a um, com `src/main/resources/assets/thefict/`: **932 correspondências, zero diferenças**. Isso comprova cópia correta dos assets para os recursos processados, **não o funcionamento dos registros Java nem o aspecto dentro do Minecraft**.

## Validação executada

Execute em PowerShell, na raiz do projeto:

```powershell
python scripts/validate_fict_assets.py
python scripts/validate_fict_geometry.py
python scripts/validate_fict_media.py
python scripts/catalog_fict_assets.py
```

Resultados da última execução:
- `ASSETS 932`, `INTEGRITY_ISSUES 0`.
- `GEO_CHECKED 23`, `WARNINGS 0`.
- `AUDIO_DECODE_OK 106`, `MODELS 24`, `WARNINGS 0`.
- Todas as `sounds.json` têm legenda correspondente em `en_us.json`.

Arquivos de auditoria: `assets_integrity_report.csv`, `assets_geometry_validation.csv`, `assets_media_validation.csv`, `assets_entity_coverage.csv`, `assets_audio_coverage.csv`, `assets_complete_provenance.csv`.

## Riscos e trabalho restante (não confundir com trabalho de Java)

- **Fidelidade:** ainda não foi feita comparação exaustiva pixel a pixel, por criatura/bioma, com imagens do jogo. Texturas originais geradas são protótipos, não réplicas exatas.
- **Áudios:** os 99 originais são provisórios. Os originais de MCD2 não foram copiados.
- **Rosters/visual:** revisar individualmente todos os modelos e variantes com gameplay real para substituir partes não fiéis.
- **Integração:** verificar GeckoLib NeoForge 1.21.1, registry IDs, renderers, fluids, sky e event listeners. **Codex é responsável pelo Java**.
- **Metadados não funcionais por si:** modelos, blockstates, sons, partículas, PNGs e OGGs só aparecem no jogo após registro.
- **Direitos:** auditar atribuições de cada resource antes de distribuir o mod publicamente sob MIT.

## Scripts auxiliares (apenas manutenção/QA)

`scripts/assemble_asset_library.py`, `scripts/generate_fict_textures.py`, `scripts/generate_fict_mob_models.py`, `scripts/generate_fict_audio.py`, `scripts/repair_asset_references.py`, `scripts/generate_echo_golem_statue.py`, `scripts/update_fict_lang.py` e os validadores.

Esses scripts **não geram o mod Java** nem representam assets de MCD2 sob licença.
