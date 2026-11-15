# The Fict — The Sift: documentação do mod

**Minecraft Java 1.21.1 · NeoForge 21.1.265 · Java 21 · `thefict`.**

## Documentos prioritários
- **[14 — Decisões confirmadas](14_decisoes_confirmadas.md)**: referência consolidada de TODAS as escolhas do criador.
- **[15 — Respostas 17–76](15_respostas_17_a_76.md)**: respostas detalhadas, sem inventar decisões.
- **[12 — Investigações pendentes](12_perguntas_ao_criador.md)**: substitui questionário repetitivo por tarefas de pesquisa.
- **[16 — Assets importados](16_assets_importados_e_pendencias.md)**: 932 arquivos de recursos, origem, validação e limitações.
- **[17 — Entrega dos assets para o Codex](17_handoff_assets_codex.md)**: 932 recursos processados, manifestos, modelo de registro e QA.
- **[18 — Referências visuais](18_visual_references.md)**: capturas e análise de cores de MCD2.
- **[19 — Fauna e assets](19_fauna_assets_referencias.md)**: modelos, sprites e Trill como partícula.

## Visão resumida
Adaptação **fiel** de The Sift (MCD2), com **exploração livre vanilla-like** em dimensão **infinita e procedural**. Todos os biomas individuais, tamanhos semelhantes. Portal **apenas em Ancient Cities**, note blocks em lugares de MCD2, toques **em qualquer ordem** e **em até 6 segundos**, quantia de batidas a verificar no áudio. Portal do Sift gerado e persistente; razão de distância **Sift:Overworld = 1:5**.

**Ichor:** fluido real coletável, fluxo como água com distância de lava, água/lava convertem-no na pedra vermelha, nadar como água e respirar como lava, barco desaparece em fogo das almas, dano/imunidades fiéis ao jogo.

**Criaturas:** Singer e Echo Golems com comportamento detalhado no doc 14; demais mobs nativos salvo bosses, mobs-chave e sculkers rosa/laranja que prendem/puxam. Nenhum mob vanilla nasce naturalmente. **Sculk incluído em Lullaby Hills**.

**Minério:** raro, encontrado naturalmente em rochas, extraído com picareta de diamante, drop de pepitas cruas, tier netherita, itens de construção e equipamento. Cada peça de armadura +1 ponto de vida máxima.

**Sem:** Sift Tides, souls de RPG, bosses, mobs inventados, minérios vanilla, ravinas, estruturas que não sejam portais, dungeons instanciadas, illager stronghold, puzzles, respawn/camas, mixins de iluminação.

**Qualidade:** texturas e áudio visados como idênticos ao MCD2, respeitando direitos de uso; somente inglês; para 1–4 jogadores e servidor dedicado. O criador avalia fidelidade no jogo e determina quando está completo.

## Índice
- [00 — Escopo inicial](00_escopo_pesquisa.md)
- [01 — Evidências/fontes](01_fontes_e_canon.md)
- [02 — Visão geral](02_visao_e_escopo.md)
- [03 — Biomas e worldgen](03_biomas_e_worldgen.md)
- [04 — Ichor, sculk, blocos, minério](04_blocos_flora_ichor_sculk.md)
- [05 — Singer, Echo Golems e demais criaturas](05_criaturas_e_combate.md)
- [06 — Tides/souls, **referência excluída**](06_sift_tides_e_sistemas.md)
- [07 — Portal musical e estruturas](07_portais_estruturas_lore.md)
- [08 — Minério, equipamento e loot](08_itens_loot_progressao.md)
- [09 — Arquitetura NeoForge](09_arquitetura_neoforge.md)
- [10 — Arte, qualidade, direitos](10_qualidade_arte_legal.md)
- [11 — Roadmap de tudo aprovado](11_roadmap_prioridades.md)
- [12 — Pendências de pesquisa](12_perguntas_ao_criador.md)
- [13 — Referências](13_referencias.md)
- [14 — Decisões confirmadas](14_decisoes_confirmadas.md)
- [15 — Respostas completas 17–76](15_respostas_17_a_76.md)
- [16 — Assets importados e pendências](16_assets_importados_e_pendencias.md)
- [17 — Handoff dos assets para o Codex](17_handoff_assets_codex.md)
- [18 — Referências visuais utilizadas](18_visual_references.md)
- [19 — Fauna e fidelidade dos modelos](19_fauna_assets_referencias.md)
- [20 — Recoloração da armadura e minério](20_recoloracao_armadura_vanilla.md)

## Evidências
[A] oficial Minecraft/Xbox; [B] comunidade/gameplay com verificação pendente; [C] adaptação técnica indispensável; [D] não identificado. Nunca confundir o que existe no MCD2 com funcionalidades excluídas pelo autor.

## Estado do repositório

O projeto tem integração Java e datapack para The Sift. As instruções de instalação, o acesso ao portal e as decisões em avaliação estão no [README principal](../README.md).

Na inspeção inicial via Corant Bridge, o projeto ainda era o template NeoForge. Os assets selecionados foram colocados em `src/main/resources/assets/thefict/`. A atribuição de Mielon está em `src/main/resources/LICENSE_MIELON`.

## Estado dos assets (11/11/2026)

Foram instalados **932 recursos**, com **231 PNG, 106 OGG, 592 JSON e 3 arquivos `.mcmeta`**. Os **932** foram comparados por SHA-256 com o diretório processado do Gradle (`build/resources/main`), sem diferenças. Validações de JSON, referências locais, áudio e geometria passaram; **integração Java e fidelidade final em gameplay ainda são trabalho do Codex e do criador**, conforme `17_handoff_assets_codex.md`. Prévias dos recursos reais em `docs/asset_previews/`.

- [27 — Integração dos 11 blocos pendentes com pixels originais do MCD2](27_importacao_direta_11_blocos_pendentes.md)
