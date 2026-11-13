# Referências visuais verificadas — The Sift

**Data:** 11/11/2026. Referências usadas apenas para observar formas, distribuição e paleta; **nenhum pixel de screenshot foi embutido no mod**. Imagens baixadas somente para pasta temporária do computador para análise de cores.

## Minecraft Dungeons II — regiões e material visual

### Singer’s Meadow
- Referência direta de combate no Sift: https://kotaku.com/app/uploads/2026/09/dungeons4.jpg
- Referência de missão de Echo Golems: https://www.mcshuo.com/uploads/articles/cover_6abc6b6b02eb21.04785280.webp
- Descrição de bioma (fonte secundária): https://minecraft.wiki/w/Dungeons_II%3ASinger%27s_Meadow
- Características visuais observadas: **sculk vermelho/rosa/magenta no solo, gramíneas altas turquesa/azul, árvores azuladas, flores amarelas/verdes/azul-claro e vinhas pálidas**. Não criar deserto ou pedra cinza predominante nesta região.
- Paleta aproximada de screenshot (amostragem, não pixels copiados): azul-petróleo, turquesa profundo, rosa queimado, salmão. RGB aproximados extraídos em `assets_reference_color_palettes.csv`.

### Humbler Huskland / Carapace
- Descrição de bioma: https://minecraft.wiki/w/Dungeons_II%3AHumbler_Huskland
- Referência visual de zona do Sift com terraços alaranjados: https://xboxwire.thesourcemediaassets.com/sites/3/Wellspring_01-5d0d7fe5f08f989d2da0-1900x1080.jpg
- Características: **pedra azul-escura sob extensões de areia/poeira, gramíneas vermelhas e amarelas e grandes fósseis**; alternância de salmão/ocre sobre base mineral azul. A captura Xbox é referência de **estilo geral do Sift**, não prova inequívoca da posição de cada detalhe em Huskland.
- **Não portar cavernas/portas de instância, bosses, dungeons ou ravinas**, por decisão do criador.

### Lullaby Hills
- Referência direta de terreno: https://cdn.mobalytics.gg/uploads/images/gamebase/20261001132716_1-ab00ac8e-d351-43ea-9c54-68fb7d71164e.jpg
- Descrição da região: https://minecraft.wiki/w/Dungeons_II%3ALullaby_Hills
- Características: **paredes de pedra cinza/azulada, patamares de gramado verde, flores brancas e água azulada**; presença de sculk confirmada diretamente pelo autor. Não pintar indiscriminadamente toda a região de rosa apenas por causa do nome.
- Paleta extraída de screenshot da área mais sombria não deve dominar a cor das superfícies superiores iluminadas; manter verdes vivos.

## Referências de fauna
- Lista de espécies: https://minecraft.wiki/w/Dungeons_II%3AThe_Sift
- O `Trill` aparece como **partícula ambiental**, não entidade: https://minecraft.wiki/w/Dungeons_II%3ATrill. **Modelos 3D anteriores do Trill são rascunhos e NÃO devem ser registrados como mob.**
- `Nuzzle` descrito como criatura pacífica semelhante a ovelha: https://minecraft.wiki/w/Dungeons_II%3ANuzzle.
- `Fusefly` é criatura hostil que explode ao morrer: https://minecraft.wiki/w/Dungeons_II%3AFusefly.
- `Hurler` lança glóbulos azulados a distância: https://minecraft.wiki/w/Dungeons_II%3AHurler.
- `Roamroot` é hostil e dispara projétil à distância: https://minecraft.wiki/w/Dungeons_II%3ARoamroot.
- `Lootkin` fica perto de baús elegantes no jogo: https://minecraft.wiki/w/Dungeons_II%3ALootkin; como o The Fict **não terá estruturas adicionais**, o comportamento precisa ser convertido para ambientação sem inventar baús.
- **Hunter, Trapper, bosses e Harmonizer/Dartback** estão excluídos conforme decisões. Não registrar como mobs mesmo que sejam referenciados em MCD2.

## Outros mods — pesquisa de licenças
- **Mielon's The Sift:** https://github.com/Arta48/Mielons-The-Sift (MIT indicada); recursos reutilizados com cópia de licença, mas são **interpretação**, não assets exatos do jogo.
- **Mielon's NeoForge port:** https://github.com/MikiKox1/mielons-the-sift-neoforge-port (cita MIT do mod e diferencia trabalho próprio de conteúdo de terceiros).
- **Wellspring:** https://modrinth.com/project/CMTgYi0U — **All Rights Reserved**. Consultar como referência geral; **nenhum recurso copiado**.
- **Otherside: The Sift:** https://www.curseforge.com/minecraft/mc-mods/the-sift-dimension-by-k-o-e — licença de redistribuição não confirmada neste levantamento; **nenhum recurso copiado**.
- **Minecraft Usage Guidelines:** https://www.minecraft.net/en-us/usage-guidelines

## O que foi criado a partir das referências
- `scripts/analyze_mcd2_palettes.py` → `docs/assets_reference_color_palettes.csv` (amostra de cores de screenshots em pasta temporária).
- `scripts/refine_sift_materials.py` → 35 texturas originais refeitas com **padrões e paletas de materiais**, sem extrair pixels de screenshots.
- Outras texturas/modelos originais ou importados em `src/main/resources/assets/thefict/` com inventário em `docs/assets_complete_provenance.csv`.

## Estado de qualidade
Os recursos originais **não podem ser chamados de cópia 1:1 de MCD2**. A qualidade final precisa de inspeção em gameplay no mod e ajuste por modelo/bioma. Toda geometria/áudio provisório deve ser claramente identificado como tal; o Codex continua responsável por registrar entidades, blocos, efeitos e GUI em Java/NeoForge.
