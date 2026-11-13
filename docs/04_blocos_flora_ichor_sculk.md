# Blocos, flora, sculk, Ichor e minério

**Escopo aprovado** em `14_decisoes_confirmadas.md`. Gameplay vanilla-like, aparência idêntica a MCD2 quando possível legalmente, sem inventar conteúdo.

## Blocos de terreno e vegetação
- Reproduzir os solos, pedras, gramas, plantas, árvores e formações visíveis em Singer's Meadow, Humbler Huskland e Lullaby Hills.
- **Todos os blocos** da dimensão são mineráveis e utilizáveis em construção.
- Nada de minérios vanilla gerados na dimensão.
- Nenhuma estrutura gerada além dos portais.
- Não adicionar blocos utilitários inventados apenas para enriquecer receita/tecnologia.

## Ichor — especificação do criador
- **Fluido real**, com fonte e fluxo, **coletável com balde** e transportável/colocável em outras dimensões.
- Velocidade de avanço/atualização do fluxo **igual à da água**; alcance de espalhamento horizontal **igual à lava**. Validar números exatos de Minecraft 1.21.1.
- **Natação e movimentação no líquido como água**.
- **Respiração como lava**: não fornece ar respirável, usar comportamento de submersão e afogamento aplicável no engine.
- **Barcos:** pegam **fogo das almas** e desaparecem ao entrar no Ichor.
- **Água ou lava + Ichor:** produz **a pedra vermelha de Singer's Meadow**. Definir prioridades de update sem criar duplicações ou geradores explosivos.
- **Dano:** o mesmo do Ichor em MCD2. Sem valor inventado até verificação.
- **Imunidade:** só criaturas que no jogo original não sofrem dano do Ichor; demais entidades vivas não são isentas por padrão. Listar tags de imunidade após levantamento.
- Textura/animação/áudio tão fiéis quanto possível à referência, com observância dos direitos de propriedade intelectual.

### Requisitos técnicos do fluido
`FluidType` e `BaseFlowingFluid` ou equivalente conforme API do NeoForge 1.21.1; fonte/flowing, `LiquidBlock`, bucket, renderer, tags e datagen. Estender a física de forma controlada; testar multiplayer, fluid updates e bordas de chunk, contato com água/lava e itens de transporte.

## Sculk
**Há sculk em Lullaby Hills**, confirmado por observação direta do criador. A pesquisa de comunidade cita sculk também no Singer’s Meadow; tratar essa informação como ponto para inspeção visual do jogo antes de distribuir no bioma.  
https://minecraft.wiki/w/Dungeons_II%3AThe_Sift  
https://minecraft.wiki/w/Dungeons_II%3ASinger%27s_Meadow

**Não adicionar** mecânica de contaminação, propagação ou sculk original sem evidência em MCD2. Reusar blocos vanilla quando visualmente correspondentes ou criar variante apenas quando existir um tipo diferente documentado.

## Minério
- Um minério novo, visualmente semelhante ao ouro, foi apontado pelo criador nas rochas amarelo-alaranjadas da missão dos Echo Golems sem Soul Blocks.
- Gera **naturalmente em pedras do Sift**, é **raro** e requer **picareta de diamante**.
- Solta **pepitas cruas do material**; nome e composição ainda sob pesquisa, não usar nome de mod de fã.
- Destinado a construção, ferramentas, armaduras e equipamentos básicos. Tier netherita, bônus de armadura +1 HP máximo por peça.
- Tem lingotes, blocos e outras formas observadas no jogo; formas não visíveis ficam como adaptações a validar.

## Testes críticos
Duas fontes de Ichor convergindo, Ichor + lava/água, retirada/colocação de balde em dimensões diferentes, nadar/afogar, barcos, mobs imunes/não imunes, geração de minério raro e loot de pepitas, Silk Touch/Fortune conforme regras vanilla aplicáveis.

## Fonte da investigação
`15_respostas_17_a_76.md`, `12_perguntas_ao_criador.md` e `13_referencias.md`. Não atribuir ao MCD2 mecânicas que só foram definidas para o mod.
