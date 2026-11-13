# Fauna do Sift — referência visual e uso correto dos modelos

**Data:** 11/11/2026. Complemento ao `14_decisoes_confirmadas.md` e `17_handoff_assets_codex.md`. Os modelos em `assets/thefict/geo` e `textures/entity` **não substituem testes no jogo**.

## Regras obrigatórias

- **Singer:** entidade persistente ligada ao portal, canta e empurra o agressor segundo as especificações do criador; usar os modelos importados sob licença apropriada, nunca cadastrar como boss.
- **Echo Golem:** ativo como entidade, inativo como estátua de bloco após retirada de Soul Block; os assets de ambos existem, registro e conversão são tarefas do Codex.
- **Trill:** **não é entidade 3D no MCD2**. É partícula ambiental voadora. Foram criadas variantes `trill_blue`, `trill_yellow`, `trill_purple` em `textures/particle/` e `particles/`. O antigo modelo fictício de Trill e sons de dor/morte/passos foram eliminados. O som de flutter original está em `sounds/ambient/trill.ogg`.
- **Sprout:** o modelo original do The Fict foi corrigido para corpo flutuante e **cinco tentáculos** com animações de idle/movimento/ação. É uma interpretação original informada pela descrição de MCD2, não uma malha extraída.
- **Hunter/Trapper:** não incluir, pois o criador excluiu as variantes que agarram e prendem.
- **Harmonizer/Dartback/Monarch e bosses:** fora do escopo; não registrar mesmo se algum mod externo os possuir.

## Aparência e comportamento a verificar no jogo

| Espécie | Informação de MCD2 identificada | Situação dos assets |
|---|---|---|
| Singer | Canto, vínculo narrativo com Echo Golems | Modelo do Mielon's, sons próprios provisórios |
| Echo Golem | Criatura cuidadora com Soul Block | Modelo do Mielon's e estátua própria |
| Nuzzle | Passivo semelhante a uma ovelha | Modelo do Mielon's |
| Trill | Efeito ambiental em grupos, **não mob** | Partículas originais |
| Fusefly | Hostil; explode quando derrotado | Geometria/skin originais para revisão |
| Sprout | Sifter flutuante com tentáculos, apoio a aliados | Geometria original revista |
| Sentinel | Sifter hostil de longo alcance, com crista | Modelo original provisório |
| Hurler | Criatura que lança glóbulos azuis | Modelo original provisório |
| Roamroot | Criatura hostil de ataques à distância | Modelo original provisório |
| Lootkin | Vive próximo de baús especiais em MCD2 | Modelo original provisório; **não inventar estrutura extra** |
| Blub, Nester, Pollinator, Scavenger, Seedling, Slabber, Stalker | Representados por recursos Mielon's compatíveis como ponto de partida | Verificação de fidelidade em jogo ainda necessária |
| Prickle, Wobble, Tuner, Bloombud | Recursos autorais provisórios | Verificação de fidelidade em jogo ainda necessária |

## Fontes de referência (conteúdo de terceiros apenas para estudo)

- Catálogo do Sift: https://minecraft.wiki/w/Dungeons_II%3AThe_Sift
- Trill como partícula: https://minecraft.wiki/w/Dungeons_II%3ATrill
- Sprout e tentáculos: https://minecraft.wiki/w/Dungeons_II%3ASprout
- Nuzzle: https://minecraft.wiki/w/Dungeons_II%3ANuzzle
- Fusefly: https://minecraft.wiki/w/Dungeons_II%3AFusefly
- Sentinel: https://minecraft.wiki/w/Dungeons_II%3ASentinel
- Hurler: https://minecraft.wiki/w/Dungeons_II%3AHurler
- Roamroot: https://minecraft.wiki/w/Dungeons_II%3ARoamroot
- Lootkin: https://minecraft.wiki/w/Dungeons_II%3ALootkin

## Arquivos de integração para o Codex

- `docs/assets_runtime_registry.json` — entradas de entidades, modelos, texturas, animações, blocos, partículas e sons com caminhos exatos.
- `docs/assets_entity_coverage.csv` — espécies com cobertura de geometria/UV/animação.
- `docs/assets_complete_provenance.csv` — procedência e hash de cada arquivo.
- `docs/asset_previews/entity_uv_sheet_preview.png` — **mapas UV reais instalados**, não uma folha de conceitos.

Todos os recursos criados aqui são materiais de arte; **o código Java e a validação em runtime cabem ao Codex**. Modelos provisórios não devem ser rotulados como reproduções exatas de MCD2.
