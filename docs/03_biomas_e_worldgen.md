# Biomas e worldgen

## Requisitos fechados
- Dimensão **infinita e procedural**.
- **Todos os biomas de MCD2**, cada região como **bioma individual**, não grupos artificiais de sub-biomas.
- Tamanho dos biomas **semelhante entre si**, sem comparar escala com mapas finitos de MCD2.
- **Não gerar ravinas** e **não gerar estruturas** além dos portais de chegada/saída.
- Cavernas, rios e lagos procedurais **permitidos**.
- **Não gerar minérios vanilla**.
- **Não permitir respawn local nem uso funcional de cama/âncora**.
- Céu e iluminação **iguais a MCD2**; **nenhum mixin de iluminação**.
- **Nenhum ciclo Sift Tide**, mesmo que exista no jogo de origem.
- Todos os blocos de terreno devem ser mineráveis e utilizáveis.

## Catálogo de regiões
| Região de MCD2 | Tratamento | Pesquisa de referência |
|---|---|---|
| **Singer's Meadow** | Bioma individual | fauna nativa, Singer, Echo Golems, flora e Ichor, portal gerado |
| **Humbler Huskland** | Bioma individual | rochas, terreno e vegetação real de MCD2 |
| **Lullaby Hills** | Bioma individual | colinas, **sculk confirmado pelo criador**, fauna e ambientação |
| **Carapace** | Nome/região da divulgação; não adicionar quarto bioma automaticamente | mapear relação com Humbler Huskland sem inventar |

Fonte comunitária sobre as três regiões: https://minecraft.wiki/w/Dungeons_II%3AThe_Sift  
Fonte oficial para nomes Meadow/Carapace: https://news.xbox.com/pt-br/2026/09/26/nova-dimensao-de-minecraft-dungeons-ii-chega-ao-minecraft-java-e-bedrock/

**Locais internos de tela/fundo laranja não entram como estruturas nem instâncias.** O autor confirmou que não serão reproduzidos. **Ravines** da wiki de MCD2 descrevem conteúdo de instância; **não gerar essas dungeons nem ravinas de terreno**. https://minecraft.wiki/w/Dungeons_II%3ARavine

## Geração geográfica
- O Overworld continua com Ancient Cities naturais, cada uma com portal; os pontos correspondentes no Sift obedecem **X/Z do Sift = X/Z do Overworld dividido por 5**.
- Portal de chegada gerado no destino, persistente, não destruído quando a entrada é danificada.
- Evitar sobreposição de portais próximos quando escala reduz coordenadas; armazenar ligação por estrutura.
- Worldgen pode distribuir os biomas pelo `BiomeSource` e `NoiseSettings` apropriados, usando dados e registries NeoForge 1.21.1.
- Primeiro inventariar a aparência real de cada bioma; não gerar paisagens de fantasia inventadas.
- Cavernas/rios/lagos só onde preservam a identidade visual, sem escavação de ravina.

## Solo e recursos
- Reproduzir os substratos do MCD2, incluindo pedra vermelha resultante de Ichor + água/lava, blocos laranja/amarelos e minério novo **raro, em rochas naturais**.
- Não inserir carvão, ferro, cobre, ouro, diamante, redstone e outros minérios vanilla como geração natural no Sift.
- Sculk presente em Lullaby Hills; a wiki também cita sculk no Singer's Meadow, mas distribuição e espécies exatas exigem conferência de jogo para fidelidade, sem criar propagação inventada.

## Céu e iluminação
Imitar **o que aparece no jogo** com dimension effects, shaders/renderer acessíveis e dados vanilla/NeoForge suportados; **mixins de iluminação proibidos**. Não inventar chuva ou meteorologia, e não ressuscitar efeitos de Sift Tides.

## Testes
1. Seeds variadas e geração em grandes distâncias para verificar presença dos três biomas e tamanhos semelhantes.
2. Nenhum minério vanilla natural, ravina ou estrutura não aprovada.
3. Portal estável e coordenadas vinculadas a Ancient Cities numa razão 1:5.
4. Ocorrência de Echo Golems apenas em Singer's Meadow; demais fauna por bioma.
5. Céu/iluminação e terrenos aprovados por inspeção **dentro do jogo**.
6. Desempenho multiplayer 1–4 jogadores, servidor dedicado e saves.

## Não perguntar de novo
Nomes dos biomas, tamanho relativo ou por que o mundo é infinito. A pesquisa deve fornecer referências específicas.
