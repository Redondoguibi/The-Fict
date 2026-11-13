# Arte, áudio, qualidade, compatibilidade e direitos

## Meta de fidelidade do autor
**Texturas do Sift literalmente iguais às de Minecraft Dungeons II. Músicas e efeitos sonoros literalmente iguais aos de MCD2.** Isso é o **critério de referência visual e auditiva**; não se deve reimaginar a direção de arte ou trocar sons deliberadamente.

**Limite legal indispensável:** não presumir que é permitido extrair ou redistribuir texturas, modelos e faixas de áudio protegidos do jogo original. Para publicação, é preciso usar material licenciado/autorizado ou produzir trabalho próprio sem distribuir arquivos extraídos indevidamente. Esse requisito de direito autoral não altera o desejo do criador de máxima fidelidade, mas precisa ser resolvido na fase de assets. Ver https://www.minecraft.net/en-us/usage-guidelines e https://www.minecraft.net/en-us/eula.

## Arte e referências
- Reproduzir biomas, Ichor, pedra vermelha, sculk de Lullaby Hills, rochas amarelo-alaranjadas, minério dourado e portais como no MCD2.
- Singer deve manter suas animações de canto e áudio, Echo Golem possui forma ativa e estátua quando Soul Block retirado.
- Nenhuma estrutura além de portais; não fazer ilustrações de ruínas/dungeons inventadas.
- Céu/iluminação fiéis a MCD2 com APIs suportadas, **sem mixins que alterem iluminação**.
- **Não adicionar partículas ou música de Sift Tides**; sistema excluído.
- Arquivos do mod devem ser rastreáveis a conteúdo original/licenciado e à referência usada.

## Acessibilidade e vanilla-like
- Interface vanilla, sem HUD de souls ou quests.
- Feedback claro para portal ativado, portal fechado por bloco de notas quebrado, Ichor e Soul Blocks.
- Respeitar controles vanilla, com poucos ou nenhum keybind adicional.
- A experiência é auditada **dentro do jogo** pelo criador.

## Idioma e compatibilidade
- **Somente inglês (`en_us`)**; não manter `pt_br` como requisito.
- Singleplayer, **servidor dedicado**, multiplayer de **1 a 4 jogadores**.
- **Nenhum mod externo** tem prioridade de compatibilidade específica.
- Publicação prevista, mas plataforma e licença ficam para fase futura.
- Só o criador decide o critério final de conclusão — não impor prazo ou checklists como aceite formal.

## Performance
- Dimension infinite worldgen, sem ravinas/estruturas extras.
- Ichor flowing + lava/water interactions com limite de atualização de chunks.
- IA dos mobs, especialmente Singer persistente junto ao portal e golems convertendo em block.
- Múltiplos portais vinculados a Ancient Cities; evitar varredura global a cada tick.
- 1–4 jogadores, TPS/MSPT, spawn em biomas, teleporte do Overworld (escala 5:1), clientes e servidor.

## Regressões importantes
| Teste | Resultado esperado |
|---|---|
| Portal de nota | Ordem livre, janela de 6 s, posições corretas |
| Quebra de note block | Fecha portal Overworld, preserva o portal Sift |
| Múltiplas Ancient Cities | Cada uma tem link consistente |
| Ichor + água/lava | Pedra vermelha de Singer's Meadow |
| Barco + Ichor | Fogo das almas e desaparecimento |
| Golem + right-click | Soul Block obtido; entidade vira estátua |
| Soul Block + estátua | Entidade restaurada |
| Singer atacado | Canta, empurra e causa 2 HP por cantada; não foge |
| Minério | Drop pepitas cruas, tier de equipamento netherita |
| Armadura completa | +4 HP máximos (=2 corações) |
| Biomas | Todos do jogo, tamanhos semelhantes, mundo infinito |
| Spawn natural | Só mobs nativos, nenhum mob vanilla |
| Contradições | Sem tides, souls HUD, bosses, ravinas e estruturas extras |

## Fontes
- https://www.minecraft.net/en-us/usage-guidelines
- https://www.minecraft.net/en-us/eula
- https://docs.neoforged.net/docs/1.21.1/misc/gametest/
