# Assets importados e produzidos — estado atual

**Atualizado em 11/11/2026.** Veja o documento detalhado [17_handoff_assets_codex.md](17_handoff_assets_codex.md), que substitui os números antigos desta página.

## Conteúdo instalado em `src/main/resources/assets/thefict/`
- **932 arquivos:** 231 PNG, 106 OGG, 592 JSON e 3 arquivos `.png.mcmeta`.
- **625 recursos provenientes do Mielon's The Sift**, sob licença MIT indicada e com atribuição preservada.
- **305 recursos originais produzidos para o The Fict**, entre texturas/modelos/definições e áudios sintetizados.
- **2 arquivos mistos/de idioma:** `sounds.json` e `lang/en_us.json`.

Todos os caminhos, tamanhos, hashes SHA-256 e origens foram catalogados em `assets_complete_provenance.csv`.

## Validação realizada
- JSON, texturas e modelos referenciados: **0 referências locais quebradas** no validador.
- **23 geometrias GeoLib** verificadas, sem alertas automáticos.
- **106 OGG** decodificados.
- **24 conjuntos de entidades** com geometria, animação e textura, incluindo variantes e projéteis.
- **106 eventos sonoros**, com legendas correspondentes em inglês.

## Limitações
Texturas e sons gerados para o The Fict são **candidatos de trabalho**, não reproduções exatas de MCD2. A maioria dos sons foi sintetizada como áudio **original provisório**, e não extraída do jogo. Os assets de Mielon's são interpretações sob MIT indicada, não uma biblioteca licenciada de arquivos de MCD2. Compatibilidade final de GeckoLib, materiais, mobs, sky rendering e registro dos assets dependem da implementação Java pelo Codex e de testes no Minecraft.

## Atribuição e direitos
`LICENSE` contém MIT do The Fict; `src/main/resources/LICENSE_MIELON` guarda a licença indicada pela fonte. O uso de recursos protegidos de Minecraft Dungeons II exige direitos apropriados; arquivos explicitamente creditados como extraídos do jogo não foram importados intencionalmente.

## Arquivos principais
- `17_handoff_assets_codex.md` — guia completo para integração pelo Codex.
- `assets_complete_provenance.csv` — origem individual de todos os recursos.
- `assets_entity_coverage.csv` / `assets_audio_coverage.csv` — inventários de entidades e áudios.
- `assets_integrity_report.csv` / `assets_media_validation.csv` / `assets_geometry_validation.csv` — resultados de QA.
- Scripts reproduzíveis e validadores em `scripts/`.

**Nenhum código-fonte Java foi alterado nesta etapa.**
