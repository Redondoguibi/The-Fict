# Roadmap — implementação de TODO o escopo aprovado

**Fases são organização técnica e não redução do conteúdo final.** O criador decide quando o mod está concluído. Prioridade: 1–4 jogadores, fidelidade máxima, Java 1.21.1/NeoForge.

## Exclusões fixas
Nenhum boss, mob-chave, sculker rosa/laranja que prende/puxa, criatura inventada, Sift Tide, souls RPG, spawn de mobs vanilla, minérios vanilla, ravina, dungeon instanciada, estrutura extra, fortaleza illager, novo puzzle, cama/âncora funcional ou mixin de iluminação.

## Backlog integral e dependências
| Sistema | Obrigatório | Dependências |
|---|---|---|
| Registro dimensão e worldgen infinito | Sim | NeoForge/data registries |
| Biomas individuais e semelhantes em escala | Todos os de MCD2 | referência visual e biome source |
| Céu/iluminação fiéis, sem mixin | Sim | APIs client/dimension effects |
| Portal em **cada Ancient City** | Sim | detectar moldura de cidade |
| Note blocks em posições exatas | Sim | mapeamento de MCD2 |
| Detecção de batidas em ordem livre, 6 s | Sim | pesquisa contagem de sons |
| Fechamento se nota quebrada | Sim | listeners/checks |
| Portal de retorno gerado e persistente | Sim | geração, estado e link |
| Escala 1 Sift : 5 Overworld | Sim | função de viagem, links |
| Jogadores/itens/veículos/mobs cruzam | Sim | teleporte e passageiros |
| Ichor real, balde, fluxo e dano | Sim | FluidType, tags e regras |
| Ichor + água/lava => pedra vermelha | Sim | regras de atualização |
| Nadar água, respirar lava, barcos fogo das almas | Sim | fluid collision |
| Todos os blocos mineráveis | Sim | loot e tags |
| Sculk em Lullaby Hills | Sim | referência visual |
| Minério raro e pepitas cruas | Sim | worldgen/loot |
| Ferramentas/armaduras tier netherita | Sim | registro de equipamento |
| Bônus +1 HP por peça | Sim | atributos de equipamento |
| Singer por portal | Sim | entidades, IA, persistência |
| Singer canta ataque de 2 HP e knockback | Sim | combate e sons |
| Echo Golem spawn Singer's Meadow | Sim | spawn/AI |
| Soul Block extraível; estátua; reativação | Sim | conversão entity↔block |
| Fauna nativa filtrada | Sim | bestiário de MCD2 |
| Alguns advancements | Permitido | dados/eventos |
| Inglês somente | Sim | `en_us.json` |
| Fidelidade máxima de textura/áudio | Sim, respeitando direitos | pipeline de assets |
| Multiplayer 1–4 e dedicated server | Sim | arquitetura e testes |

## Etapas de desenvolvimento
1. **Base técnica:** build cliente/servidor, registries de dimensão, noise settings, dados de biomas e teleporte inicial.
2. **Portais completos:** detectar todas Ancient Cities, note blocks nas posições, toques livres em 6 s, portal de Sift, retorno, razão 1:5, break detection, entidades e multiplayer.
3. **Geografia completa:** biomas, cavernas, rios/lagos, substratos, sculk Lullaby, céu e iluminação fiéis sem mixins, sem ravinas nem minérios vanilla.
4. **Ichor completo:** fonte/fluxo/balde, água/lava, pedra vermelha, dano e imunidades, barcos/natação/respiração.
5. **Vida do Sift:** Singer por portal e reação ao ataque, Echo Golems naturais/estátua/Soul Block, demais mobs nativos filtrados com AI fiel.
6. **Minério e recursos:** raro, drop de pepitas, lingotes, blocos, equipamentos e armaduras do tier netherita e vida máxima.
7. **Arte e áudio:** fidelidade literal referencial, revisão de direitos de assets, efeitos, sons, textos ingleses, alguns avanços.
8. **Teste no jogo:** reprodução MCD2 avaliada pelo criador em gameplay, singleplayer/servidor 1–4 pessoas, performance, regressão e bugs.

## Pesquisa em paralelo (não solicitar resposta do criador)
- Contagem de batidas do som do portal.
- Posições dos blocos de notas em Ancient City de MCD2.
- Identidade do minério dourado em pedras amarelo-alaranjadas.
- Dano real de Ichor, imunidades, entidades e líquido.
- Relação de fauna e filtragem de sculkers de puxão.
- Visual de sculk em Lullaby Hills, céu, texturas e efeitos.
- Limitações de redistribuição de assets do jogo.

## Garantias de implementação
Não inferir funcionalidade por título de local que no MCD2 tem “fundo laranja”; as estruturas instanciadas estão excluídas. Não fazer “MVP com só dois biomas” como substituto do escopo. O projeto pode ser construído em fases internas, mas o alvo é integral.
