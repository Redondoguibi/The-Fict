package com.redondoguibi.fict;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(TheFict.MODID)
@PrefixGameTestTemplate(false)
public final class SiftGameTests {
    private SiftGameTests() {}

    @GameTest(template = "sift_test_floor")
    public static void pairedSicklesStrikeAndHealFromActualDamage(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        Vec3 start = test.absoluteVec(new Vec3(2.5, 2, 3.5));
        player.moveTo(start.x, start.y, start.z, -90, 8);
        player.setNoGravity(true);
        var sickle = SiftEquipment.SIFT_SICKLE.get();
        var main = new ItemStack(sickle);
        var off = new ItemStack(sickle);
        player.setItemSlot(EquipmentSlot.MAINHAND, main);
        player.tick();
        test.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) == 7
                && player.getAttributeValue(Attributes.ATTACK_SPEED) == 2, "One sickle should have 7 damage and 2 attack speed");
        test.assertTrue(!sickle.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "The ability should require both sickles");

        player.setItemSlot(EquipmentSlot.OFFHAND, off);
        for (int i = 0; i < 12; i++) {
            player.tick();
        }
        var meleeTarget = test.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 2, 3));
        meleeTarget.getAttribute(Attributes.MAX_HEALTH).setBaseValue(30);
        meleeTarget.setHealth(30);
        player.attack(meleeTarget);
        test.assertTrue(meleeTarget.getHealth() == 16 && main.getDamageValue() == 1 && off.getDamageValue() == 1,
                "The paired attack should deal 14 damage and wear both sickles");
        meleeTarget.discard();

        var primary = test.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 2, 3));
        var splash = test.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 2, 4));
        primary.getAttribute(Attributes.MAX_HEALTH).setBaseValue(30);
        primary.setHealth(30);
        splash.setHealth(1);
        float primaryHealth = primary.getHealth();
        float splashHealth = splash.getHealth();
        player.setHealth(5);
        test.assertTrue(sickle.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "The paired use should launch an arc");
        test.assertTrue(!sickle.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "The paired use should respect its cooldown");
        test.runAfterDelay(9, () -> {
            float actualDamage = primaryHealth - primary.getHealth() + splashHealth - splash.getHealth();
            test.assertTrue(primary.getHealth() == 13 && !splash.isAlive(),
                    "The projectile should deal 3 plus melee damage to its target and splash nearby targets");
            test.assertTrue(Math.abs(player.getHealth() - (5 + actualDamage * 0.5F)) < 0.001F,
                    "Healing should be half the health actually lost, excluding overkill");
            test.succeed();
        });
    }

    @GameTest(template = "sift_test_floor")
    public static void ichorReactsInEitherPlacementOrder(GameTestHelper test) {
        BlockPos water = new BlockPos(2, 1, 2);
        BlockPos lava = new BlockPos(5, 1, 2);
        var ichor = SiftFluids.ICHOR.get().defaultFluidState().createLegacyBlock();
        test.setBlock(water, Blocks.WATER);
        test.setBlock(water.east(), ichor);
        test.assertBlockPresent(SiftBlocks.REACTION_STONE.get(), water.east());
        test.setBlock(lava.east(), ichor);
        test.setBlock(lava, Blocks.LAVA);
        test.assertBlockPresent(SiftBlocks.REACTION_STONE.get(), lava.east());
        test.succeed();
    }

    @GameTest(template = "sift_test_floor")
    public static void soulBlockPreservesGolem(GameTestHelper test) {
        BlockPos local = new BlockPos(4, 2, 4);
        BlockPos pos = test.absolutePos(local);
        SiftMob golem = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.ECHO_GOLEM), local);
        golem.setHealth(13);
        var id = golem.getUUID();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        golem.mobInteract(player, InteractionHand.MAIN_HAND);
        test.assertBlockPresent(SiftBlocks.STATUE.get(), local);
        test.assertTrue(!golem.isAlive(), "The active golem remained after soul extraction");

        ItemStack soul = player.getInventory().items.stream()
                .filter(stack -> stack.is(SiftBlocks.SOUL_BLOCK.get().asItem())).findFirst().orElseThrow();
        SiftBlocks.STATUE.get().useItemOn(soul, test.getBlockState(local), test.getLevel(), pos, player,
                InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        test.assertBlockPresent(Blocks.AIR, local);
        test.assertTrue(soul.isEmpty(), "The soul block was not consumed");
        test.assertTrue(test.getLevel().getEntity(id) instanceof SiftMob restored && restored.getHealth() == 13,
                "The restored golem lost its identity or health");
        test.succeed();
    }

    @GameTest(template = "sift_test_floor")
    public static void armorAddsHealthOnlyWhileEquipped(GameTestHelper test) {
        var mob = test.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        float initial = mob.getMaxHealth();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            String part = switch (slot) {
                case HEAD -> "helmet";
                case CHEST -> "chestplate";
                case LEGS -> "leggings";
                case FEET -> "boots";
                default -> throw new IllegalArgumentException(slot.toString());
            };
            mob.setItemSlot(slot, BuiltInRegistries.ITEM.get(TheFict.id("sift_gold_" + part)).getDefaultInstance());
        }
        test.runAfterDelay(2, () -> {
            test.assertTrue(mob.getAttributeValue(Attributes.MAX_HEALTH) == initial + 4, "Four armor pieces should grant four health");
            mob.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            test.runAfterDelay(2, () -> {
                test.assertTrue(mob.getMaxHealth() == initial + 3, "Removing the helmet should remove one health");
                test.succeed();
            });
        });
    }

    @GameTest(template = "sift_test_floor")
    public static void singerRetaliatesWithTwoHealth(GameTestHelper test) {
        var singer = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.SINGER), new BlockPos(3, 2, 3));
        var attacker = test.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 2, 3));
        float initial = attacker.getHealth();
        singer.hurt(test.getLevel().damageSources().mobAttack(attacker), 1);
        test.assertTrue(attacker.getHealth() == initial - 2, "A retaliatory song should deal two damage");
        test.assertTrue(attacker.getDeltaMovement().x > 0, "The song should push the attacker away from the singer");
        test.succeed();
    }

    @GameTest(template = "sift_test_floor", timeoutTicks = 90)
    public static void pollinatorGlobWaitsBeforeBurstingAndSparesSifters(GameTestHelper test) {
        var level = test.getLevel();
        var pollinator = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.POLLINATOR), new BlockPos(1, 2, 4));
        var nester = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.NESTER), new BlockPos(4, 2, 3));
        var pig = test.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 5));
        float pigHealth = pig.getHealth();
        float nesterHealth = nester.getHealth();
        var glob = new SiftSpit(level, pollinator);
        Vec3 start = test.absoluteVec(new Vec3(4.5, 4, 4.5));
        glob.setPos(start.x, start.y, start.z);
        glob.setDeltaMovement(0, -0.5, 0);
        level.addFreshEntity(glob);
        test.runAfterDelay(50, () -> {
            test.assertTrue(!glob.isRemoved() && pig.getHealth() == pigHealth, "A glob should stay active through its fuse");
        });
        test.runAfterDelay(65, () -> {
            test.assertTrue(glob.isRemoved() && pig.getHealth() < pigHealth && pig.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "A glob should damage and slow nearby targets when its fuse expires");
            test.assertTrue(nester.getHealth() == nesterHealth, "A pollinator glob should spare other sifters");
            test.assertBlockPresent(Blocks.STONE, new BlockPos(4, 1, 4));
            test.succeed();
        });
    }

    @GameTest(template = "sift_test_floor", timeoutTicks = 95)
    public static void pollinatorProjectileIsTimed(GameTestHelper test) {
        assertProjectileRelease(test, SiftSpecies.POLLINATOR, SiftShot.ICHOR_POD);
    }

    @GameTest(template = "sift_test_floor", timeoutTicks = 95)
    public static void scavengerProjectileIsTimed(GameTestHelper test) {
        assertProjectileRelease(test, SiftSpecies.SCAVENGER, SiftShot.SCULK_DART);
    }

    @GameTest(template = "sift_test_floor", timeoutTicks = 95)
    public static void sentinelProjectileIsTimed(GameTestHelper test) {
        assertProjectileRelease(test, SiftSpecies.SENTINEL, SiftShot.SENTINEL_ROTOR);
    }

    @GameTest(template = "sift_test_floor", timeoutTicks = 95)
    public static void hurlerProjectileIsTimed(GameTestHelper test) {
        assertProjectileRelease(test, SiftSpecies.HURLER, SiftShot.BLUE_GLOB);
    }

    @GameTest(template = "sift_test_floor", timeoutTicks = 95)
    public static void roamrootProjectileIsTimed(GameTestHelper test) {
        assertProjectileRelease(test, SiftSpecies.ROAMROOT, SiftShot.THORN_BURR);
    }

    private static void assertProjectileRelease(GameTestHelper test, SiftSpecies species, SiftShot shot) {
        var level = test.getLevel();
        var target = test.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(7, 2, 3));
        target.setInvulnerable(true);
        var shooter = test.spawnWithNoFreeWill(SiftEntities.type(species), new BlockPos(2, 2, 3));
        int release = SiftCombatTiming.projectileReleaseTicks(species);
        // Validate the launch impulse before collision or gravity can alter it.
        var probe = new SiftSpit(level, shooter);
        probe.shot().launch(probe, target);
        test.assertTrue(Math.abs(probe.getDeltaMovement().length() - shot.speed) < 0.15,
                species + " must launch with the configured initial speed");
        shooter.performRangedAttack(target, 1);
        test.assertTrue(shooter.hasPendingRangedShot() && shooter.mcd2ActionStartTick() >= 0,
                species + " must start its cast before projectile spawn");
        test.assertTrue(level.getEntitiesOfClass(SiftSpit.class, shooter.getBoundingBox().inflate(2),
                projectile -> projectile.getOwner() == shooter).isEmpty(),
                species + " created a projectile on its first animation frame");
        test.runAfterDelay(release + 1, () -> {
            var projectiles = level.getEntitiesOfClass(SiftSpit.class, shooter.getBoundingBox().inflate(20),
                    projectile -> projectile.getOwner() == shooter);
            test.assertTrue(projectiles.size() == 1,
                    species + " must release exactly one projectile at its keyframe (found " + projectiles.size() + ")");
            var projectile = projectiles.getFirst();
            test.assertTrue(projectile.shot() == shot && projectile.getDefaultGravity() == shot.gravity,
                    species + " must preserve its projectile variant and gravity");
            var saved = new CompoundTag();
            projectile.saveWithoutId(saved);
            var loaded = new SiftSpit(SiftEntities.SPIT.get(), level);
            loaded.load(saved);
            test.assertTrue(loaded.shot() == shot, species + " projectile must survive loading");
            test.succeed();
        });
    }

    @GameTest(template = "sift_test_floor")
    public static void fuseflyMeleeDamageMatchesAnimationWindup(GameTestHelper test) {
        assertAnimatedMeleeWindup(test, SiftSpecies.FUSEFLY);
    }

    @GameTest(template = "sift_test_floor")
    public static void sproutMeleeDamageMatchesAnimationWindup(GameTestHelper test) {
        assertAnimatedMeleeWindup(test, SiftSpecies.SPROUT);
    }

    private static void assertAnimatedMeleeWindup(GameTestHelper test, SiftSpecies species) {
        var mob = test.spawnWithNoFreeWill(SiftEntities.type(species), new BlockPos(4, 2, 4));
        var target = test.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(5, 2, 4));
        mob.setTarget(target);
        float health = target.getHealth();
        test.assertTrue(mob.isWithinMeleeAttackRange(target), "Test target was placed outside melee reach");
        var goal = new SiftAnimatedMeleeGoal(mob);
        test.assertTrue(goal.canUse(), species + " has no valid target");
        goal.tick(); // Start the windup; do not apply damage on the first frame.
        test.assertTrue(mob.mcd2ActionSequence() > 0 && target.getHealth() == health,
                species + " must animate before applying contact damage");
        int windup = SiftCombatTiming.meleeWindupTicks(species);
        for (int i = 0; i < windup - 1; i++) {
            goal.tick();
        }
        test.assertTrue(target.getHealth() == health,
                species + " hit its target before the visual contact frame");
        goal.tick();
        test.assertTrue(target.getHealth() < health,
                species + " did not deal damage at the contact keyframe");
        test.succeed();
    }

    @GameTest(template = "sift_test_floor")
    public static void everySiftMobHasRegisteredSpawnEgg(GameTestHelper test) {
        for (SiftSpecies species : SiftSpecies.values()) {
            var id = TheFict.id(species.id + "_spawn_egg");
            test.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id)
                            instanceof net.minecraft.world.item.SpawnEggItem,
                    "Missing spawn egg for " + species.id);
        }
        test.succeed();
    }

    @GameTest(template = "sift_test_floor", timeoutTicks = 180)
    public static void monarchSweepHealsAndLeavesDormantShards(GameTestHelper test) {
        var level = test.getLevel();
        var boss = (SiftMonarch) test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.MONARCH), new BlockPos(3, 2, 3));
        var target = test.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 2, 3));
        boss.setInvulnerable(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80);
        target.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        target.setHealth(80);
        boss.setHealth(220);
        boss.setTarget(target);
        var fight = new SiftMonarchGoal(boss);
        test.runAfterDelay(3, () -> {
            fight.tick();
            test.assertTrue(SiftMonarchGoal.Move.fromKind(boss.mcd2ActionKind()) == SiftMonarchGoal.Move.SWEEP,
                    "The Monarch should start the matching sweep animation");
            test.runAfterDelay(23, () -> {
                fight.tick();
                test.assertTrue(target.getHealth() == 80, "The sweep hit before its animation made contact");
            });
            test.runAfterDelay(24, () -> {
                fight.tick();
                test.assertTrue(target.getHealth() == 71 && Math.abs(boss.getHealth() - 227.2F) < 0.001F,
                        "The sweep should heal the Monarch for 80% of the target's lost health"
                                + " (target " + target.getHealth() + ", Monarch " + boss.getHealth()
                                + ", action tick " + (level.getGameTime() - boss.mcd2ActionStartTick()) + ")");
                var shards = level.getEntitiesOfClass(SiftMonarchShard.class, boss.getBoundingBox().inflate(6),
                        shard -> shard.getOwner() == boss);
                test.assertTrue(shards.size() == 8 && shards.stream().noneMatch(SiftMonarchShard::fired),
                        "The sweep should leave eight stationary shards");
            });
            test.runAfterDelay(147, () -> {
                test.assertTrue(target.getHealth() < 71, "The delayed soul shards never struck their target");
                test.assertTrue(Math.abs(boss.getHealth() - 227.2F) < 0.001F,
                        "Soul shard damage should not heal the Monarch");
                test.succeed();
            });
        });
    }

    @GameTest(template = "sift_test_floor", timeoutTicks = 90)
    public static void monarchCreatesOnlyOneEchoAndRemovesItOnDeath(GameTestHelper test) {
        var level = test.getLevel();
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) {
                test.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        var boss = (SiftMonarch) test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.MONARCH), new BlockPos(4, 2, 4));
        var target = test.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 2, 4));
        boss.setHealth(150);
        boss.setTarget(target);
        var fight = new SiftMonarchGoal(boss);
        test.runAfterDelay(3, () -> {
            fight.tick();
            test.assertTrue(SiftMonarchGoal.Move.fromKind(boss.mcd2ActionKind()) == SiftMonarchGoal.Move.CLONE,
                    "Below 65% health the Monarch should begin the split");
            test.runAfterDelay(25, () -> {
                fight.tick();
                var echoes = level.getEntitiesOfClass(SiftMonarch.class, boss.getBoundingBox().inflate(10),
                        SiftMonarch::isEcho);
                test.assertTrue(echoes.size() == 1, "The Monarch did not summon exactly one echo");
                var echo = echoes.getFirst();
                test.assertTrue(echo.getMaxHealth() == 56 && !echo.shouldDropExperience()
                                && !echo.shouldDropLoot() && !echo.summonEcho(level)
                                && !boss.summonEcho(level),
                        "The echo must have its own health and may not grant rewards or duplicate the encounter");
                boss.kill();
                test.assertTrue(echo.isRemoved(), "The echo must vanish when its original dies");
                test.succeed();
            });
        });
    }

    @GameTest(template = "sift_test_floor")
    public static void sproutPrefersPollinatorsAndRemovesItsBuff(GameTestHelper test) {
        // The stone-floor template leaves all blocks above it as generated.
        // Keep this sightline clear even when the test lands in natural terrain.
        for (int x = 2; x <= 6; x++) {
            for (int y = 2; y <= 6; y++) {
                test.setBlock(new BlockPos(x, y, 4), Blocks.AIR);
            }
        }
        var sprout = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.SPROUT), new BlockPos(2, 2, 4));
        var sentinel = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.SENTINEL), new BlockPos(4, 2, 4));
        var pollinator = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.POLLINATOR), new BlockPos(6, 2, 4));
        var target = test.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 7));
        sprout.setTarget(target);
        sentinel.setTarget(target);
        pollinator.setTarget(target);
        float pollinatorHealth = pollinator.getMaxHealth();
        float sentinelHealth = sentinel.getMaxHealth();
        var beam = new SiftSproutGoal(sprout);
        test.assertTrue(beam.canUse(), "The sprout should find a visible ally in combat");
        beam.start();
        for (int tick = 0; tick < 16; tick++) {
            beam.tick();
        }
        test.assertTrue(pollinator.getMaxHealth() > pollinatorHealth && sentinel.getMaxHealth() == sentinelHealth,
                "The beam should prioritize the pollinator");
        beam.stop();
        test.assertTrue(pollinator.getMaxHealth() == pollinatorHealth, "The beam should remove its temporary buff when interrupted");
        test.succeed();
    }

    @GameTest(template = "sift_test_floor")
    public static void sproutDeathEnragesOnlyNearbySiftersWithoutStacking(GameTestHelper test) {
        var level = test.getLevel();
        var nester = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.NESTER), new BlockPos(4, 2, 3));
        var roamer = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.ROAMROOT), new BlockPos(4, 2, 5));
        float before = nester.getMaxHealth();
        float unrelated = roamer.getMaxHealth();
        for (int z : new int[]{3, 5}) {
            var sprout = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.SPROUT), new BlockPos(2, 2, z));
            sprout.hurt(level.damageSources().generic(), 1000);
        }
        test.assertTrue(Math.abs(nester.getMaxHealth() - before * 1.2) < 0.001,
                "Nearby sifters should receive one persistent enrage buff");
        test.assertTrue(roamer.getMaxHealth() == unrelated, "Unrelated mobs should be unaffected");
        test.succeed();
    }

    @GameTest(template = "sift_test_floor")
    public static void largerMobsHaveMatchingCollisionDimensions(GameTestHelper test) {
        int x = 2;
        for (var species : new SiftSpecies[]{SiftSpecies.NESTER, SiftSpecies.STALKER, SiftSpecies.SCAVENGER, SiftSpecies.POLLINATOR}) {
            var mob = test.spawnWithNoFreeWill(SiftEntities.type(species), new BlockPos(x++, 2, 3));
            double scale = switch (species) {
                case NESTER -> 1.25;
                case STALKER, SCAVENGER -> 1.30;
                default -> 1.0;
            };
            test.assertTrue(Math.abs(mob.getScale() - scale) < 0.001, "Unexpected visual scale for " + species.id);
            test.assertTrue(Math.abs(mob.getBbWidth() - species.width * scale) < 0.001
                    && Math.abs(mob.getBbHeight() - species.height * scale) < 0.001,
                    "Collision dimensions should follow the visual scale for " + species.id);
        }
        test.succeed();
    }

    @GameTest(template = "sift_test_floor", timeoutTicks = 240)
    public static void cityNotesOpenAndKeepTheReturnPortal(GameTestHelper test) {
        var overworld = test.getLevel();
        var sift = overworld.getServer().getLevel(SiftPortals.SIFT);
        test.assertTrue(sift != null, "The Sift was not loaded in the test server");
        BlockPos cityOrigin = test.absolutePos(new BlockPos(8, 3, 20));
        Rotation rotation = Rotation.CLOCKWISE_90;
        String template = "minecraft:ancient_city/city_center/city_center_1";
        var manager = overworld.getStructureManager();
        manager.getOrCreate(net.minecraft.resources.ResourceLocation.parse(template)).placeInWorld(
                overworld, cityOrigin, cityOrigin, new StructurePlaceSettings().setRotation(rotation),
                overworld.getRandom(), 2);

        var city = overworld.registryAccess().registryOrThrow(Registries.STRUCTURE).get(BuiltinStructures.ANCIENT_CITY);
        var element = StructurePoolElement.single(template).apply(StructureTemplatePool.Projection.RIGID);
        var piece = new PoolElementStructurePiece(manager, element, cityOrigin, element.getGroundLevelDelta(), rotation,
                element.getBoundingBox(manager, cityOrigin, rotation), LiquidSettings.IGNORE_WATERLOGGING);
        ChunkPos cityChunk = new ChunkPos(cityOrigin);
        var start = new StructureStart(city, cityChunk, 0, new PiecesContainer(java.util.List.of(piece)));
        var structures = overworld.structureManager();
        structures.setStartForStructure(SectionPos.of(cityOrigin), city, start, overworld.getChunkAt(cityOrigin));
        BlockPos[] notes = new BlockPos[8];
        for (int i = 0; i < notes.length; i++) {
            BlockPos note = cityOrigin.offset(new BlockPos(11, 17, 17 + i).rotate(rotation));
            notes[i] = note;
            structures.addReferenceForStructure(SectionPos.of(note), city, cityChunk.toLong(), overworld.getChunkAt(note));
            overworld.setBlockAndUpdate(note, Blocks.NOTE_BLOCK.defaultBlockState());
        }
        BlockPos entry = cityOrigin.offset(new BlockPos(13, 18, 20).rotate(rotation));
        for (int i = 0; i < notes.length - 1; i++) {
            playNote(test, notes[i]);
        }
        test.assertTrue(overworld.isEmptyBlock(entry), "An incomplete set of notes opened the portal");
        test.runAfterDelay(121, () -> {
            playNote(test, notes[7]);
            test.assertTrue(overworld.isEmptyBlock(entry), "Expired notes opened the portal");
            for (int i : new int[]{4, 2, 0, 6, 1, 3, 5}) {
                playNote(test, notes[i]);
            }
            var portal = SiftBlocks.PORTAL.get();
            test.assertTrue(overworld.getBlockState(entry).is(portal), "The rotated city's frame did not open");
            var item = new ItemEntity(overworld, entry.getX() + 0.5, entry.getY(), entry.getZ() + 0.5,
                    Items.STONE.getDefaultInstance());
            var outbound = portal.getPortalDestination(overworld, item, entry);
            test.assertTrue(outbound != null && outbound.newLevel() == sift, "The city portal did not route to the Sift");
            int x = Math.floorDiv(entry.getX(), 5);
            int z = Math.floorDiv(entry.getZ(), 5);
            BlockPos returnPortal = BlockPos.betweenClosedStream(x, sift.getMinBuildHeight(), z, x, sift.getMaxBuildHeight() - 1, z)
                    .filter(pos -> sift.getBlockState(pos).is(portal)).findFirst().map(BlockPos::immutable).orElseThrow();
            test.assertTrue(sift.getBiome(returnPortal).unwrapKey().orElseThrow().location().getNamespace().equals(TheFict.MODID),
                    "The return portal generated outside a Sift biome");
            overworld.removeBlock(notes[3], false);
            test.runAfterDelay(11, () -> {
                test.assertTrue(overworld.isEmptyBlock(entry), "The city portal stayed open after losing a note block");
                test.assertTrue(sift.getBlockState(returnPortal).is(portal), "The return portal closed with the city portal");
                var inbound = portal.getPortalDestination(sift, item, returnPortal);
                test.assertTrue(inbound != null && inbound.newLevel() == overworld, "The Sift portal lost its city link");
                test.succeed();
            });
        });
    }

    private static void playNote(GameTestHelper test, BlockPos pos) {
        var level = test.getLevel();
        level.getBlockState(pos).triggerEvent(level, pos, 0, 0);
    }

    @GameTest(template = "sift_test_floor", timeoutTicks = 200)
    public static void husklandIchorPondHasASealedBed(GameTestHelper test) {
        var level = test.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var features = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        BlockPos origin = test.absolutePos(new BlockPos(3, 88, 3));
        for (BlockPos block : BlockPos.betweenClosed(origin.offset(-15, -10, -15), origin.offset(15, -1, 15))) {
            level.setBlock(block, Blocks.STONE.defaultBlockState(), 2);
        }
        var basin = features.get(TheFict.id("huskland_ichor_pond"));
        test.assertTrue(basin != null && basin.place(level, generator, RandomSource.create(118), origin),
                "The Ichor pond should carve a basin on a solid plateau");
        var ichor = SiftFluids.ICHOR.get();
        test.assertTrue(level.getFluidState(origin.below(2)).is(ichor) && level.isEmptyBlock(origin.below()),
                "The pond should contain Ichor and open to the sky");
        int columns = 0;
        for (BlockPos block : BlockPos.betweenClosed(origin.offset(-15, -7, -15), origin.offset(15, -2, 15))) {
            if (!level.getFluidState(block).is(ichor)) {
                continue;
            }
            if (block.getY() == origin.getY() - 2) {
                columns++;
            }
            for (Direction direction : Direction.values()) {
                if (direction != Direction.UP) {
                    var adjacent = block.relative(direction);
                    test.assertTrue(level.getFluidState(adjacent).is(ichor)
                            || level.getBlockState(adjacent).isFaceSturdy(level, adjacent, direction.getOpposite()),
                            "The pond should be sealed below its surface");
                }
            }
        }
        test.assertTrue(columns > 55, "The pond should cover a substantial surface");
        test.succeed();
    }

    @GameTest(template = "sift_test_floor", timeoutTicks = 200)
    public static void siftTerrainHasDistinctElevationsAndMeadowPools(GameTestHelper test) {
        var level = test.getLevel().getServer().getLevel(SiftPortals.SIFT);
        test.assertTrue(level != null, "The Sift was not loaded in the test server");
        var chunks = level.getChunkSource();
        var generator = chunks.getGenerator();
        var randomState = chunks.randomState();
        var regions = new HashMap<String, TerrainSample>();
        for (int x = -1800; x <= 1800; x += 137) {
            for (int z = -1800; z <= 1800; z += 137) {
                String biome = generator.getBiomeSource().getNoiseBiome(
                                QuartPos.fromBlock(x), QuartPos.fromBlock(80), QuartPos.fromBlock(z), randomState.sampler())
                        .unwrapKey().orElseThrow().location().getPath();
                int ground = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
                int surface = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
                regions.computeIfAbsent(biome, key -> new TerrainSample()).add(ground, surface > ground);
            }
        }
        var meadow = regions.get("singers_meadow");
        var huskland = regions.get("humbler_huskland");
        var hills = regions.get("lullaby_hills");
        test.assertTrue(regions.size() == 3 && regions.values().stream().allMatch(region -> region.columns > 80),
                "All three biomes should occupy substantial parts of the Sift");
        test.assertTrue(meadow.flooded > 0 && meadow.flooded * 3 < meadow.columns,
                "Singer's Meadow should contain local basins and enough exposed ground");
        test.assertTrue(huskland.flooded * 20 < huskland.columns && hills.flooded * 20 < hills.columns,
                "Uplands should sit clear of the Ichor basins");
        test.assertTrue(huskland.mean() > meadow.mean() + 12 && hills.mean() > huskland.mean() + 12,
                "Meadow, Huskland and Lullaby Hills should have distinct elevation profiles");
        test.assertTrue(hills.highest - hills.lowest > 40, "Lullaby Hills should have substantial vertical relief");
        test.succeed();
    }

    private static final class TerrainSample {
        private int columns;
        private int flooded;
        private int heightTotal;
        private int lowest = Integer.MAX_VALUE;
        private int highest = Integer.MIN_VALUE;

        private void add(int height, boolean underwater) {
            columns++;
            if (underwater) {
                flooded++;
            }
            heightTotal += height;
            lowest = Math.min(lowest, height);
            highest = Math.max(highest, height);
        }

        private double mean() {
            return (double) heightTotal / columns;
        }
    }
}
