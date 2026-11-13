# Portal musical, Ancient Cities e ligação dimensional

## Requisitos exatos do autor
- **Somente Ancient Cities** do Overworld recebem portais ativáveis. A estrutura é a **moldura de portal central**, não um portal de livre construção.
- O jogador coloca os **blocos de notas nos locais exatos do MCD2**.
- Deve tocar as notas/batidas correspondentes ao **som do Sift**; número exato **a pesquisar**.
- **TOCAR EM QUALQUER ORDEM**. Não verificar sequência ordenada nem impor melodia fixa ao usuário.
- Janela entre os toques necessários: **6 segundos**.
- Depois de aberto, portal fica ativo **enquanto todos os blocos musicais exigidos estiverem presentes**. Quebrar **um** o fecha.
- **Cada Ancient City tem portal**. **Sift:Overworld = 1:5** em coordenadas horizontais.
- Portal **gerado no Sift** como em MCD2, para retorno. Destruição de um portal no Overworld **não remove o portal do Sift**.
- Entram **jogadores, itens, veículos e criaturas**; IA nativa evita voluntariamente o portal, conforme arquivo de mobs.
- **Não existe nenhuma outra estrutura gerada planejada**: sem illager stronghold, dungeons, ravinas instanciadas, ruínas extras ou puzzle de missão.

## Pesquisa necessária
- Disposição exata de note blocks sobre a plataforma de MCD2/Ancient City.
- Quantas batidas/notas audíveis pertencem ao “sonzinho do Sift”; evitar copiar a exigência de ordem de outro mod de fã.
- Aparência e animação da moldura e do portal na Ancient City, e do **portal gerado no Sift**.
- Comportamento do retorno e relação entre múltiplos pares de portais.
Referências:
- https://minecraft.wiki/w/Dungeons_II%3ADeep_Dark_Portal
- https://minecraft.wiki/w/Dungeons_II%3AThe_Sift
- https://www.minecraft.net/pt-br/article/minecraft-dungeons-ii-music

## Modelo técnico
1. Identificar Ancient City por estruturas/placement em servidor e reconhecer a moldura central.
2. Validar note blocks em posições exatas, sem destruir construção do jogador desnecessariamente.
3. Registrar toques no intervalo de **6 segundos** e contabilizá-los sem armazenar **ordem** como condição de sucesso.
4. Quantidade de batidas é parâmetro pesquisável; não assumir 8 só porque um mod de fã usa oito.
5. Ao cumprir requisito, ativar portal e render/som/partículas.
6. Observar quebra de qualquer note block usado: desativar a moldura no Overworld. **Não desativar a correspondente no Sift**.
7. Calcular destino usando `siftX = floor/round(overworldX / 5)`, idem Z, escolha de arredondamento e pareamento por IDs de estruturas definidos em testes.
8. Gerar portal do Sift permanentemente ligado ao original; entrada e retorno seguros, anti-loop e tratamento de save.
9. Teleporte de entidades/itens/veículos; lidar com chunk load e sincronização multiplayer.
10. Associar Singer à primeira ativação do portal, evitar duplicatas e garantir que não entre no portal.

## E se o portal do Overworld for destruído?
**A resposta do criador é simples: o portal do Sift continua lá.** Não inventar mecanismo de destruição sincronizada nem obrigar quest de resgate. A escolha de destino do retorno em caso de origem inativa precisa ser resolvida tecnicamente sem contradizer o portal persistente do Sift.

## Estruturas excluídas
Nenhum local que em MCD2 é carregado sobre “fundo laranja” será reproduzido como dungeon/instância. **Não adicionar fortalezas illager.** Só portais naturais em cada Ancient City e seus correspondentes gerados no Sift.

## Lore
É permitido manter relações visuais/biológicas de Singer, Echo Golems e Soul Blocks. **Sem história de campanha, quests, chaves ou puzzles adicionais**.

## QA
- Toques em ordem aleatória abrem; tempo máximo 6s; quebrar note block fecha.
- Diversas Ancient Cities geram portais pareados na escala 1:5; retorno correto com 1–4 jogadores.
- Portal dentro do Sift persiste após a destruição da entrada.
- Nenhuma estrutura extra aparece, nem portais fora de Ancient Cities.
- Mobs comuns se afastam da entrada sem tornar teleporte de outros tipos de entidades impossível.
