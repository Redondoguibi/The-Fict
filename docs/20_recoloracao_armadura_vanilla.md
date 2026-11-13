# Correção de equipamentos e minério com base nos sprites vanilla

**Projeto:** The Fict — Minecraft Java 1.21.1 NeoForge  
**Estado:** arquivos recoloridos instalados pelo Corant Bridge; **renderização no jogo não testada**.

## Alteração efetuada

Foram substituídas **16 texturas PNG** que anteriormente tinham sido desenhadas de maneira inadequada.

- **4 ícones de armadura** (capacete, peitoral, calças e botas): recoloração de texturas vanilla de netherita.
- **2 mapas UV da armadura equipada**: recoloração dos verdadeiros `netherite_layer_1.png` e `netherite_layer_2.png`, mantendo tamanho **64×32**, faces, transparência e posicionamento.
- **6 ícones adicionais** de ferramentas, ingote e pepita, seguindo o estilo real do jogo.
- **4 blocos**, incluindo minérios e blocos metálicos, usando os padrões vanilla de ouro como base para recoloração.

Os originais empregados foram lidos diretamente do **cliente Minecraft 1.21.1 instalado na máquina do projeto**, em `%APPDATA%/.minecraft/versions/1.21.1/1.21.1.jar`. Não foram criados recortes de sprites a partir de uma imagem gerada.

**Backup das versões substituídas:** `docs/asset_backups/pre_vanilla_repalette/`.

**Identificador técnico provisório:** `sift_gold` (não é apresentado como nome oficial de MCD2). O nome anterior `unidentified_sift_metal` foi substituído em recursos e JSONs correspondentes para eliminar um nome de trabalho inadequado. **A identificação canônica do minério segue pendente.**

## Verificações

- Dimensões dos PNGs e transparência idênticas às texturas vanilla de referência.
- Modelos de item, JSON de blocos, blockstates e caminhos agora referem `sift_gold`.
- Teste automático de referências locais: **sem erros** após a mudança.
- Prévia privada de QA gravada em `docs/asset_previews/sift_gold_vanilla_recolor_QA.png`.
- Hash e fonte individual de cada recoloração: `docs/assets_vanilla_repalette_audit.csv`.
- Script reproduzível: `scripts/recolour_sift_equipment_from_vanilla.py`.

## Direitos e distribuição MIT

**ATENÇÃO:** esses PNGs são **obras modificadas a partir de assets oficiais da Mojang**, não ativos de autoria original do The Fict. Portanto, **não presumir que os PNGs recoloridos possam ser licenciados sob MIT** só porque o código do mod é MIT. Para uma publicação pública, verificar os direitos/condições de uso dos assets de Minecraft e, quando necessário, substituí-los por desenhos 100% próprios com o mesmo encaixe UV.

A recoloração atendeu à solicitação de aproveitar a geometria visual da armadura vanilla. Isso não resolve automaticamente a questão de distribuição pública.

## Limitações

- Os recursos são **provisórios até teste visual dentro do Minecraft** e aprovação do criador.
- A aparência do minério de Minecraft Dungeons II **ainda não foi identificada com segurança**. A nova arte é uma recoloração do minério de ouro vanilla, e não uma cópia comprovada do MCD2.
- Não foi alterado Java. O Codex deve registrar os recursos, incluindo mapeamento do equipamento e das texturas de armadura corretas da versão 1.21.1.
