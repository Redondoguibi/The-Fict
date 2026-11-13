# The Fict — sincronização de animações, direção e ovos de spawn (12/11/2026)

## Escopo executado

Minecraft 1.21.1 / NeoForge 21.1.265 / GeckoLib 4.8.4. Correção dos nove mobs de malha MCD2 previamente importados, sincronização de disparos/ataques e inclusão de ovos para todas as criaturas de `SiftSpecies`.

### 1. Modelos orientados para frente

O `Mcd2ExactMeshRenderer.java` aplicava `180 - yaw` a todos os modelos glTF importados. Esse 180° adicional deixava os mobs virados para trás. Alterado para `-yaw`, sem modificar topologia, UV ou textura dos modelos.

### 2. Relógio de animações e ações

- Um `MCD2_ACTION_TICK` sincronizado registra o **gameTime do mundo** no instante da ação. A renderização usa o mesmo relógio cliente/servidor; isso evita perder ações quando um cliente passa a observar uma entidade já existente.
- As animações de idle/walk reiniciam em transições de estado e têm uma tolerância de três ticks para microparadas de navegação.
- O início da animação de disparo ocorre antes da criação do projétil. `SiftMob` guarda um alvo e libera o projétil quando chega o tick de lançamento, usando `SiftCombatTiming`. O alvo inválido ou morto cancela o lançamento.
- `SiftRangedGoal` foi estendido a Pollinator, Scavenger, Sentinel, Hurler e Roamroot, com cooldown que respeita a duração do clipe.
- O contato dos ataques de Fusefly e Sprout é executado após o windup, em `SiftAnimatedMeleeGoal`, preservando o disparo de efeitos de impacto no momento do contato.
- A habilidade de suporte de Sprout tem 100 ticks. O clipe original Lifelink é reproduzido acelerado de modo proporcional a essa duração; `stop()` cancela imediatamente o estado de suporte.

| Mob | Disparo após (ticks) | Clipe completo (ticks, aprox.) | Próximo disparo após (ticks) |
|---|---:|---:|---:|
| Pollinator | 7 | 12 | 68 |
| Scavenger | 5 | 9 | 27 |
| Sentinel | 31 | 59 | 65 |
| Hurler | 22 | 39 | 46 |
| Roamroot | 13 | 23 | 32 |

O início de cada animação é vinculado ao evento no servidor; um projétil que já colidiu pode apresentar velocidade menor quando observado posteriormente — por isso o teste de velocidade compara a velocidade inicial, separadamente da interação do projétil com o mundo.

### 3. Ovos de spawn

O registro em `SiftEntities.java` percorre todas as **22** espécies de `SiftSpecies` e cria `<species>_spawn_egg` para cada uma. O creative tab The Fict já percorre `SiftBlocks.ITEMS`, incluindo esses itens.

Foram mantidas sem repintura as dez texturas de ovos anteriores. Criadas mais 12 artes 16×16 em RGBA com silhuetas e detalhes específicos, alinhadas à linguagem visual dos ícones existentes:

`bloombud`, `blub_carapace`, `blub_meadows`, `fusefly`, `hurler`, `lootkin`, `prickle`, `roamroot`, `sentinel`, `sprout`, `tuner`, `wobble`.

Para cada uma foi criado `assets/thefict/models/item/<id>_spawn_egg.json` (item/generated, camada0), e `lang/en_us.json` agora tem nomes para os 22 ovos. Os 22 PNGs usam desenhos distintos (confirmado por SHA-256).

### Arquivos alterados / criados

- `src/main/java/com/redondoguibi/fict/SiftMob.java`
- `src/main/java/com/redondoguibi/fict/SiftSpecies.java`
- `src/main/java/com/redondoguibi/fict/SiftRangedGoal.java`
- `src/main/java/com/redondoguibi/fict/SiftEntities.java`
- `src/main/java/com/redondoguibi/fict/Mcd2ExactMeshRenderer.java`
- `src/main/java/com/redondoguibi/fict/SiftSproutGoal.java`
- `src/main/java/com/redondoguibi/fict/SiftGameTests.java`
- **Novos** `SiftCombatTiming.java`, `SiftAnimatedMeleeGoal.java`
- **Novos** `scripts/generate_sift_spawn_eggs.py`, `scripts/validate_sift_eggs_timing.py`
- `assets/thefict/lang/en_us.json`, 12 novos sprites PNG e 12 modelos JSON de itens

Backup dos arquivos Java e de idioma anteriores em:
`docs/asset_backups/pre_nov12_timing_orientation_spawn_eggs/`.

### Revisão / testes realizados

1. `./gradlew.bat build --offline --console=plain`: **BUILD SUCCESSFUL**.
2. `python scripts/validate_sift_eggs_timing.py`: valida 22 ovos/texturas/modelos/nomes, exclusividade dos ícones, orientação e tempos de lançamentos vs. clipes/cooldowns.
3. `runGameTestServer`: registros em `build/sift-gametest/logs/latest.log`. Última execução de 12/11/2026, ~18:01, **18 de 18 required tests passed**, incluindo testes isolados para os cinco projéteis, registro dos 22 ovos e tempo de contato de Fusefly/Sprout.
4. Validadores do acervo MCD2 anteriores devem continuar comprovando texturas/UV/71 clipes, sem reprocessamento de modelos nesta alteração.

**Limitação:** não foi realizada uma inspeção visual do cliente Minecraft nesta sessão. A rotação foi corrigida no código e os tempos foram testados no servidor; recomenda-se uma verificação visual de frente/lado/costas, escala de hitbox e ações com o jogo aberto antes da homologação da arte.

### Como reproduzir

```powershell
python scripts/validate_sift_eggs_timing.py
python scripts/validate_mcd2_nine.py
.\gradlew.bat build --offline
.\gradlew.bat runGameTestServer --offline
```

### Prévia comparativa dos ovos

`docs/asset_previews/sift_spawn_eggs_22.png` mostra os 22 ovos lado a lado (sprites PNG reais, escala ampliada com nearest-neighbor, não arte conceitual). As dez texturas já presentes no mod foram preservadas; os outros doze PNGs são novos.

### Verificação adicional da compatibilidade visual anterior

`python scripts/validate_mcd2_nine.py`: **PASS**, preservando as nove malhas, UVs, texturas originais e 71 animações com as hitboxes já corrigidas.

O validador amplo antigo `scripts/validate_fict_assets.py` não concluiu nesta sessão (processo retornou código de interrupção do Windows). Isso não invalida os testes específicos ou o GameTestServer, mas não deve ser registrado como sucesso desse validador geral.
