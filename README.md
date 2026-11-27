# The Fict

Mod para Minecraft Java 1.21.1 com NeoForge 21.1.265. The Fift tem três biomas procedurais, fauna própria, Ichor e depósitos de Sift Gold. Os textos no jogo estão em inglês.

## Como jogar

1. Coloque `thefict-1.0.0.jar` e [GeckoLib 4.8.4 para NeoForge](https://modrinth.com/mod/geckolib/version/gFmrC8Ru) na pasta `mods` da instalação Minecraft 1.21.1. Use Java 21 e NeoForge 21.1.265.
2. Encontre uma Ancient City e sua moldura central de deepslate reforçada. Coloque oito blocos musicais em uma fileira no piso da plataforma, dois blocos à frente da moldura, centralizados na abertura.
3. Toque cada bloco uma vez, em qualquer ordem, no intervalo de seis segundos. Clique esquerdo, clique direito e pulsos de redstone podem tocar os blocos. Deixe o espaço sobre cada bloco musical livre.
4. Atravesse a abertura. O portal de retorno é criado no Sift com as coordenadas horizontais divididas por cinco. Ele continua disponível depois que um bloco musical da entrada é quebrado.

Em Creative, a aba **The Fict** reúne o conteúdo registrado. Em um mundo de teste com comandos, use `/gamemode spectator` e `/execute in thefict:the_sift run tp @s 0 120 0` para inspecionar a dimensão diretamente.

O relevo atualizado aparece em chunks gerados com o JAR novo. Para comparar os três biomas sem encontrar emendas com o relevo anterior, abra um mundo de teste novo. Use `/locate biome thefict:singers_meadow`, `/locate biome thefict:humbler_huskland` e `/locate biome thefict:lullaby_hills` dentro do Sift.

## Materiais em Survival

- Corte Cobbled Siftslate no stonecutter para fazer tijolos, lajes, escadas e muros. Funda a pedra para recuperar Siftslate liso.
- Use as tábuas de Ash Willow e Overgrown Willow para fabricar portas, alçapões, cercas, portões, botões e placas de pressão. Use o machado para descascar os troncos e recolha mudas das copas para replantar as árvores.
- Combine vidro e Ichor Reaction Stone para fabricar Ichor Glass. A bancada transforma o vidro em painéis.
- As pedras dos biomas (Meadow Ochre, Huskland Blue/Red/Orange, Lullaby Cliff Rock e Pale Stone) viram lajes, escadas e muros na bancada ou no cortador de pedras; quatro delas também viram tijolos (2×2).
- Siftslate segue a linha do deepslate: pedregulho → polido → tijolos → ladrilhos; tijolos rachados na fornalha.
- Quatro blocos de areia da Huskland formam arenito; a fornalha o deixa liso, e a bancada o corta e cinzela.
- Meadow Blue, Ash Willow e Overgrown Willow têm o conjunto completo de madeira, incluindo placas.

## Configuração

Em **Mods > The Fict > Config**, ou nos arquivos `config/thefict-common.toml` (mundo e criaturas; num servidor vale o do servidor) e `config/thefict-client.toml` (visual):

- tamanho dos biomas e raridade das tocas do Monarca e dos fragmentos de carapaça;
- vida, dano, velocidade, tamanho e chance de nascer de cada criatura, mais multiplicadores gerais;
- dano do ichor, partículas douradas, painéis do céu e distância de visão dentro do ichor.

Mudanças de geração só valem para chunks novos.

## Compilar e testar

No PowerShell, na raiz do projeto:

```powershell
.\gradlew.bat build
.\gradlew.bat runGameTestServer
.\gradlew.bat runClient
```

O JAR fica em `build/libs/thefict-1.0.0.jar`. Os GameTests verificam a janela musical, o portal numa moldura rotacionada, a ligação entre as dimensões, a reação do Ichor, a conversão de Echo Golem, o canto de retaliação e os atributos da armadura.

## Decisões em avaliação

- Ichor aplica dois pontos de dano por segundo de contato. A intensidade e a lista de imunidades ainda precisam de comparação com o MCD2.
- **Sift Gold** é o nome de trabalho. O clima visual, as animações, as populações e o comportamento de cada espécie precisam de revisão em jogo. A atribuição dos recursos de Mielon está em `src/main/resources/LICENSE_MIELON`.
