# Áudios do The Fict — integração revisada dos assets autorizados de Dungeons II

**Data:** 12/11/2026. Este relatório substitui a conclusão parcial anterior, que procurava principalmente pelos nomes exibidos das criaturas e deixou de reconhecer os codinomes da biblioteca.

## Resultado efetivo

- Biblioteca examinada: 4.135 OGGs na pasta local Dungeons (autorizado)/Mobs (áudios).
- **319 arquivos OGG importados de origens autorizadas, por cópia binária com SHA-256 idêntico**. Inclui as 66 cópias da primeira tentativa e outras 253 da segunda.
- **100 eventos sonoros** do mod associados aos arquivos importados; **130 eventos** registrados no total em assets/thefict/sounds.json.
- 340 arquivos OGG agora presentes em src/main/resources/assets/thefict/sounds.
- **0 sons sintéticos de criaturas ativos** de acordo com docs/assets_original_audio.csv (antes eram 70 eventos gerados).
- 9 eventos de criaturas que não têm gravação homóloga no acervo estão silenciosos, em vez de reproduzir uma síntese falsa.
- Os 4 eventos órfãos da antiga entidade genérica Sifter foram removidos (a classe SiftSpecies não registra uma espécie chamada SIFTER).
- 10 composições e efeitos autorais do mod continuam inalterados, pois a pasta autorizada contém sons de criaturas, mas não os arquivos de áudio correspondentes aos ambientes/músicas/portais.
- Os arquivos da biblioteca original foram preservados.

**Corretude:** os nomes de exibição no jogo não são os nomes dos arquivos de origem. A correspondência foi reconstruída a partir de codinomes internos, conferidos na documentação comunitária do MCD2 e nos arquivos de áudio e modelos locais. Não confundir Singer (Healthy Warden) com Tuner (Singing Bean).

## Mapeamento confirmado por codinome

| Mob do mod | Codinome de origem | Pasta de áudio |
|---|---|---|
| Singer | Healthy Warden | Mob_Unkillable/HealthyWarden |
| Echo Golem | Caretaker Golem | Mob_Unkillable/Caretaker |
| Blub (inclui Meadows/Carapace) | Jelly Bunny | Mob_Unkillable/JellyBunny |
| Nester | Wild Sentinel | Mob_Hostile/MobType1/WildSentinel |
| Nuzzle | Herd | Mob_Unkillable/Herd |
| Pollinator | Groobler Sentinel | Mob_Hostile/MobType1/GrooblerSentinel |
| Seedling | Baby Sentinel | Mob_Hostile/MobType1/BabySentinel |
| Slabber | Camo | Mob_Unkillable/Camo |
| Stalker | Melee Scavenger | Mob_Hostile/MobType1/ScavengerMelee |
| Lootkin | ChestFinder / Crawler-ChestFinder | Mob_Unkillable/ChestFinder |
| Tuner | Singing Bean | Mob_Unkillable/SingingBean |
| Sprout | Floaty/Flying Sentinel | Mob_Hostile/MobType1/FlyingSentinel |
| Bloombud | Wellspring Melee | Mob_Hostile/MobType1/WellspringMelee |
| Fusefly | Pufflet | Mob_Hostile/MobType1/Pufflet |
| Hurler | Bonker | Mob_Hostile/MobType1/Bonker |
| Roamroot | Wellspring Ranged Fella | Mob_Hostile/MobType1/WellspringRangedMob |
| Sentinel | Crested Sentinel | Mob_Hostile/MobType1/CrestedSentinel |
| Scavenger | Ranged Scavenger | Mob_Hostile/MobType1/ScavengerRanged |
| Wobble | Wobble | Mob_Companion/Wobble |
| Prickle | Prickle | Mob_Companion/Prickle |

**Blub:** as variantes Meadows e Carapace possuem vozes ambientes próprias, que agora são registradas separadamente. Os saltos usam o som JellyBunny de origem. O deslocamento das criaturas foi mapeado com cuidado: algumas fontes longas de movimento são tocadas com espaçamento mínimo para não sobrepor repetidamente a cada passo (ex.: Scavenger, Prickle, Sprout).

## Áudios de ação sincronizados

- Sentinel / Scavenger / Pollinator / Hurler / Roamroot: preparo do ataque, soltura do projétil e impacto usando os sons da criatura correta.
- Pollinator: também tem um som separado para o estouro da cápsula após aterrissagem.
- Fusefly: som próprio de explosão no evento de morte.
- Bloombud: som de impacto no ataque corpo a corpo bem-sucedido.
- Nester e Stalker: som de antecipação da investida e som do golpe.
- Sprout: início do fortalecimento, conexão do feixe e interrupção do feixe.
- Singer: voz original Healthy Warden tanto na ambientação quanto no efeito de canto já registrado.

Os gatilhos foram conectados no código Java, sem mudar o comportamento base das criaturas e sem tocar áudio de projétil antes de sua soltura.

## Eventos intencionalmente silenciosos, por falta de gravação equivalente na biblioteca

- Singer: hurt, death, step.
- Blub: hurt, death.
- Scavenger: ambient.
- Slabber: death.
- Tuner: hurt, death.

Estes **9 eventos não foram substituídos por um som original porque o catálogo fornecido não contém a gravação correspondente**. Em vez de manter sons sintéticos ou associar vozes de criaturas diferentes, o código evita tentar reproduzi-los. São ainda limitações de cobertura, não áudio extraído do jogo.

## Sons do ambiente ainda exclusivos do The Fict

A biblioteca Dungeons (autorizado) fornecida contém 4.135 OGGs de criaturas, sem áudios identificados para ichor, portal, trilhas de Singer's Meadow, Humbler Huskland ou Lullaby Hills. Por isso estes 10 arquivos autorais registrados no inventário **não foram falsamente rotulados como áudio oficial do jogo**:

- ambient/ichor_bubble.ogg
- ambient/ichor_flow.ogg
- ambient/ichor_burn.ogg
- ambient/soul_block_remove.ogg
- ambient/soul_block_restore.ogg
- ambient/portal_hum.ogg
- ambient/portal_close_original.ogg
- music/singers_meadow_ambient_original.ogg
- music/humbler_huskland_ambient_original.ogg
- music/lullaby_hills_ambient_original.ogg

Há ainda outros 11 efeitos já presentes (sons de portal, de sonorous deepslate e de trill), não substituídos neste passe; consulte docs/assets_complete_provenance.csv para procedência. Isso não é prova de que sejam gravações originais do Dungeons. Caso novos assets de ambiente/música sejam disponibilizados com a autorização correspondente, a integração desses efeitos poderá ser concluída sem inventar sons.

## Integridade e compilação

- Comando: .\gradlew.bat compileJava processResources --offline --no-daemon --console=plain
- Resultado: **BUILD SUCCESSFUL**.
- Comando: py -3 scripts/verify_authorized_dungeons_audio.py
- Resultado: **0 erros**, 319 hashes verificados na origem, no destino e no pacote de recursos; 319 clips OGG decodificados integralmente; 130 eventos revisados.
- Comando: py -3 scripts/validate_fict_assets.py
- Resultado: uma falha existente não relacionada a som, no parent de models/item/_vines.json.

**Não foi realizado teste interativo de audição no Minecraft**. Os hashes e a compilação verificam a integridade dos arquivos, não substituem revisão auditiva de timbre, volume, variação e sincronia real em jogo.

## Arquivos de suporte e recuperação

- docs/assets_dungeons_audio_import.csv — manifesto completo (319 arquivos).
- docs/assets_audio_coverage.csv — amostras e duração dos arquivos em uso.
- docs/assets_original_audio.csv — 10 recursos autorais sem origem na pasta Dungeons.
- scripts/sync_authorized_dungeons_audio.py — importação inicial por nomes expostos.
- scripts/apply_dungeons_codenames_audio.py — segunda importação pelos codinomes e conexão dos eventos (executar somente depois da primeira).
- scripts/verify_authorized_dungeons_audio.py — auditoria de arquivo/manifesto/recursos.
- docs/backups/sounds_before_dungeons_2026-11-12.zip — backup anterior à primeira importação.
- docs/backups/sounds_before_dungeons_codenames_2026-11-12.zip — backup do estado intermediário.

A autorização do conteúdo na pasta local foi informada pelo usuário para uso neste projeto. Ela não implica uma licença geral de redistribuição dos assets oficiais.
