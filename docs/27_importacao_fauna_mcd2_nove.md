# The Fict — importação dos 9 modelos originais de MCD2 / The Sift

Data: 12/11/2026.

## Objetivo e resultado

Foram substituídos os renderizadores das espécies `lootkin`, `prickle`, `tuner`, `wobble`, `sentinel`, `sprout`, `fusefly`, `hurler` e `roamroot` por um renderer dedicado de **malhas triangulares animadas**, mantendo as fontes originais na pasta local `Dungeons (autorizado)/`.

A conversão **não recria os modelos com cubos**. Os arrays de índices e de UV usam os mesmos valores dos arquivos GLB do MCD2. A posição de cada vértice é calculada a partir das juntas/pesos e das trilhas originais de animação (translação, escala e quaternion); os movimentos foram reamostrados a **20 amostras/segundo**, com interpolação no renderizador. Portanto: **topologia, UV e textura preservadas**; **curvas de animação são reproduzidas por amostragem/interpolação**, não por execução contínua dos GLBs no runtime.

| Espécie | Triângulos do modelo original | Animações GLB convertidas | Modelo-fonte |
|---|---:|---:|---|
| lootkin | 146 | 3 | Friendlies (texturas talvez)/Crawler-Chestfinder/SK_Crawler-ChestFinder.glb |
| prickle | 368 | 4 | Friendlies (texturas talvez)/Puke/SK_Prickle.glb |
| tuner | 620 | 10 | Friendlies (texturas talvez)/SingingBean/SK_SingingBean.glb |
| wobble | 894 | 7 | Friendlies (texturas talvez)/PogoFrog/SK_Wobble.glb |
| sentinel | 838 | 8 | Enemies (texturas talvez)/Sentinels/CrestedSentinel/SK_CrestedSentinel.glb |
| sprout | 368 | 8 | Enemies (texturas talvez)/Sentinels/FloatySentinel/SK_FloatySentinel.glb |
| fusefly | 3688 | 15 | Enemies (texturas talvez)/Pufflet/SK_Pufflet.glb |
| hurler | 1224 | 7 | Enemies (texturas talvez)/Bonker/SK_Bonker.glb |
| roamroot | 1026 | 9 | Enemies (texturas talvez)/WellspringRangedFella/SK_WellspringRanged.glb |

São **9 modelos, 9 PNGs de textura copiados byte a byte, 71 animações** e 9 metadados JSON. A textura correta para cada espécie está em `textures/entity/<id>/<id>.png`. Cada arquivo `mcd2_mesh/<id>.json` registra caminho da fonte original, papéis das animações e nomes dos clipes convertidos.

## Integração NeoForge

- `Mcd2ExactMeshRenderer.java`: desenha os triângulos da malha deformada pelos quadros pré-convertidos; usa os PNGs do jogo.
- `SiftEntityRenderers.java`: usa o novo renderer apenas para as nove espécies, sem alterar os demais.
- `SiftMob.java`: sincroniza o número e o tipo de ação para disparar a animação correta no cliente.
- `SiftSproutGoal.java`: sinaliza a animação de suporte de Sprout (Lifelink), distinta do ataque.
- `scripts/bake_mcd2_nine.py`: reproduz toda a conversão a partir dos GLB/PNG autorizados, exigindo NumPy.
- `scripts/validate_mcd2_nine.py`: confirma exatidão de bytes das 9 texturas, triângulos, UV, estrutura de todos os clipes.

As animações de idle, locomoção e ação usam seus GLBs originais. Para os mobs que as têm, também são carregadas animações de reação a dano/morte; os demais clipes especializados estão convertidos e arquivados no JAR, mas **nem todos os 71 são acionados pela IA atual**. Os geos e animações antigos permanecem no projeto como assets de legado, mas não são renderizados para essas nove espécies.

## Comandos e verificações

```powershell
python scripts/bake_mcd2_nine.py
python scripts/validate_mcd2_nine.py
./gradlew.bat build --offline
```

Validações executadas:
- PASS: 9 PNGs idênticos byte a byte às respectivas texturas do acervo autorizado.
- PASS: mesmo número e índices dos triângulos, mesmo conjunto de UVs em 9 malhas.
- PASS: 71 arquivos de animação convertidos, decodificáveis e com dimensão consistente.
- PASS: compilação e build de NeoForge (JAR `thefict-1.0.0.jar`) com os 9 modelos e 71 clipes empacotados.

## Limites ainda não homologados em gameplay

- **Não houve verificação visual dentro do cliente Minecraft**: orientação, escala em relação às hitboxes, shading, transparência, emissivos e todos os estados animados ainda precisam de conferência em execução.
- A aparência preserva a malha e textura originais, mas **não reproduz necessariamente shaders, materiais e efeitos especiais próprios do motor de MCD2**.
- Animações são reamostradas, não o esqueleto GLB original interpretado continuamente.
- Não houve alteração na IA, nos danos ou nas hitboxes dessas espécies.
- Os novos recursos derivados diretamente de MCD2 **não devem ser confundidos com a licença MIT dos assets Mielon's**; consultar a autorização/condições aplicáveis para eventual redistribuição pública.

Os registros gerais de assets pré-existentes em `docs/assets_complete_provenance.csv` cobrem a biblioteca anterior e não substituem este manifesto específico.

## Correção posterior — UV e hitboxes (12/11/2026)

Após inspeção do mod em gameplay, foi reportado mapeamento de texturas incorreto e colisores desproporcionais. Os dois erros foram encontrados e corrigidos.

### UV

`scripts/bake_mcd2_nine.py` aplicava `uv[:,1] = 1.0 - uv[:,1]`. Isso invertia verticalmente as coordenadas TEXCOORD_0 do GLB e, em diversos mobs, selecionava outra parte do atlas MCD2. A inversão foi removida; agora os pares UV exportados são **idênticos aos do GLB fonte**, preservando o eixo V original. Os nove arquivos `mcd2_mesh/*.fmesh` foram regenerados e conferidos. As texturas PNG permanecem byte a byte iguais às originais.

### Hitboxes corrigidas

Os limites foram medidos a partir das malhas reais das animações originais de `idle` e `walk`, usando largura AABB horizontal e altura máxima em blocos. Os parâmetros em `SiftSpecies.java` agora são:

| Mob | Hitbox anterior (largura × altura) | Hitbox corrigida |
|---|---|---|
| Lootkin | 0,55 × 0,65 | **1,05 × 1,55** |
| Prickle | 0,70 × 0,65 | **1,08 × 0,80** |
| Tuner | 0,75 × 1,00 | **1,68 × 2,00** |
| Wobble | 0,60 × 0,75 | **1,65 × 1,20** |
| Sentinel | 0,90 × 1,65 | **2,10 × 1,75** |
| Sprout | 0,80 × 1,05 | **1,80 × 3,70** |
| Fusefly | 0,65 × 0,65 | **0,60 × 1,02** |
| Hurler | 1,15 × 1,60 | **1,60 × 1,30** |
| Roamroot | 0,95 × 1,25 | **2,00 × 3,15** |

**Sprout:** tentáculos que se estendem horizontalmente durante animações **não foram incluídos integralmente** na largura da colisão corporal, seguindo a ideia de que membros móveis não tornam o corpo inteiro um obstáculo de vários blocos. A altura total cobre a silhueta animada. Hitboxes de Minecraft são AABBs rígidas e aproximadas, não colisores precisos por triângulo.

### Verificações adicionais

- `python scripts/validate_mcd2_nine.py`: agora verifica as UVs originais **sem inversão**, valida a topologia e os 71 clips, confirma os 9 PNGs e testa a cobertura de colisão em `idle`/`walk` (com exceção declarada dos tentáculos móveis do Sprout).
- `./gradlew.bat build --offline`: **BUILD SUCCESSFUL**, incluindo compilação Java e empacotamento de recursos.
- Testes dentro do cliente Minecraft ainda são necessários para homologação visual, escala percebida e colisão em situações de gameplay.
