package com.redondoguibi.fict;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Content consistency on the loaded game, not just on files: every The Fict block
 * has an item, a non-empty loot table and an English name, and every building
 * block (stairs, slabs, walls, bricks, sandstone, planks, signs...) is craftable.
 * Also writes the registered block list for scripts/audit_sift_blocks.py.
 */
@GameTestHolder(TheFict.MODID)
@PrefixGameTestTemplate(false)
public final class SiftContentTests {
    /** Blocks that are placed by the game itself, not by players. */
    private static final Set<String> TECHNICAL = Set.of("sift_portal", "ichor", "monarch_perch", "ichor_cauldron");
    private static final Pattern BUILDING = Pattern.compile(
            ".*(_slab|_stairs|_wall|_bricks|_tiles|polished_.*|.*sandstone.*|_planks|_fence|_fence_gate|_door"
                    + "|_trapdoor|_button|_pressure_plate|_sign|_wood)$");

    private SiftContentTests() {}

    @GameTest(template = "sift_test_floor")
    public static void everyBlockHasItemLootAndName(GameTestHelper test) {
        var server = test.getLevel().getServer();
        List<String> problems = new ArrayList<>();
        List<String> registered = new ArrayList<>();
        Set<String> crafted = new HashSet<>();
        for (var holder : server.getRecipeManager().getRecipes()) {
            var result = holder.value().getResultItem(server.registryAccess());
            if (!result.isEmpty()) {
                crafted.add(BuiltInRegistries.ITEM.getKey(result.getItem()).getPath());
            }
        }
        for (Block block : BuiltInRegistries.BLOCK) {
            var key = BuiltInRegistries.BLOCK.getKey(block);
            if (!key.getNamespace().equals(TheFict.MODID)) {
                continue;
            }
            String id = key.getPath();
            registered.add(id);
            if (TECHNICAL.contains(id) || block instanceof LiquidBlock) {
                continue;
            }
            boolean wallSign = id.endsWith("_wall_sign");
            if (!wallSign && block.asItem() == Items.AIR) {
                problems.add(id + ": no item");
            }
            LootTable loot = server.reloadableRegistries().getLootTable(block.getLootTable());
            if (loot == LootTable.EMPTY) {
                problems.add(id + ": empty loot table");
            }
            if (!Language.getInstance().has(block.getDescriptionId())) {
                problems.add(id + ": no English name");
            }
            if (!wallSign && !id.contains("_ore") && BUILDING.matcher(id).matches() && !crafted.contains(id)) {
                problems.add(id + ": building block with no recipe");
            }
        }
        try {
            Files.write(Path.of("thefict_registered_blocks.txt"), registered);
        } catch (IOException ignored) {
            // The list only feeds the offline asset audit.
        }
        test.assertTrue(problems.isEmpty(), String.join("; ", problems));
        test.succeed();
    }

    @GameTest(template = "sift_test_floor")
    public static void blubIsOneMobWhoseLookIsSaved(GameTestHelper test) {
        SiftMob blub = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.BLUB), new BlockPos(2, 2, 2));
        blub.setVariant(2);
        test.assertTrue("blub_carapace".equals(blub.meshName()), "Variant 2 should use the Carapace Blub mesh");
        var tag = new net.minecraft.nbt.CompoundTag();
        blub.saveWithoutId(tag);
        SiftMob copy = SiftEntities.type(SiftSpecies.BLUB).create(test.getLevel());
        test.assertTrue(copy != null, "Blub could not be created");
        copy.load(tag);
        test.assertTrue(copy.variant() == 2, "The Blub's biome look was not saved");
        test.succeed();
    }

    @GameTest(template = "sift_test_floor")
    public static void configStatsApplyOnSpawn(GameTestHelper test) {
        SiftMob nester = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.NESTER), new BlockPos(2, 2, 2));
        test.assertTrue(nester.getMaxHealth() == (float) SiftConfig.health(SiftSpecies.NESTER),
                "Nester health should come from the config");
        test.assertTrue(Math.abs(nester.getScale() - SiftConfig.size(SiftSpecies.NESTER)) < 1e-6,
                "Nester size should come from the config");
        test.succeed();
    }

    /** Ore -> scrap -> (furnace) nugget -> with gold, in the crafting table, an ingot. */
    @GameTest(template = "sift_test_floor")
    public static void siftGoldFollowsTheNetheriteStyleChain(GameTestHelper test) {
        var recipes = test.getLevel().getServer().getRecipeManager();
        var scrap = BuiltInRegistries.ITEM.get(TheFict.id("sift_gold_scrap"));
        var nugget = BuiltInRegistries.ITEM.get(TheFict.id("sift_gold_raw_nugget"));
        var ingot = BuiltInRegistries.ITEM.get(TheFict.id("sift_gold_ingot"));
        var smelted = recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(scrap)), test.getLevel());
        test.assertTrue(smelted.isPresent()
                && smelted.get().value().getResultItem(test.getLevel().registryAccess()).is(nugget),
                "Smelting Sift Gold Scrap should give a Sift Gold Nugget");
        test.assertTrue(recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(nugget)), test.getLevel()).isEmpty(),
                "A nugget must no longer smelt straight into an ingot");
        List<ItemStack> grid = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            grid.add(i < 4 ? new ItemStack(nugget) : i < 8 ? new ItemStack(Items.GOLD_INGOT) : ItemStack.EMPTY);
        }
        var crafted = recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,
                net.minecraft.world.item.crafting.CraftingInput.of(3, 3, grid), test.getLevel());
        test.assertTrue(crafted.isPresent()
                && crafted.get().value().getResultItem(test.getLevel().registryAccess()).is(ingot),
                "4 nuggets + 4 gold ingots should craft a Sift Gold Ingot");
        var ore = BuiltInRegistries.BLOCK.get(TheFict.id("lullaby_hill_rock_sift_gold_ore"));
        BlockPos pos = new BlockPos(1, 2, 1);
        test.setBlock(pos, ore);
        var drops = Block.getDrops(ore.defaultBlockState(), test.getLevel(), test.absolutePos(pos), null, null,
                new ItemStack(Items.DIAMOND_PICKAXE));
        test.assertTrue(drops.size() == 1 && drops.getFirst().is(scrap), "Sift Gold ore should drop scrap: " + drops);
        test.succeed();
    }

    /** The Sift template takes diamond or netherite gear; the netherite template takes it back. */
    @GameTest(template = "sift_test_floor")
    public static void siftGoldUpgradesWorkBothWays(GameTestHelper test) {
        Item template = item("thefict:sift_gold_upgrade_smithing_template");
        Item netheriteTemplate = Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE;
        Item ingot = item("thefict:sift_gold_ingot");
        for (String piece : new String[]{"sword", "pickaxe", "axe", "shovel", "hoe",
                "helmet", "chestplate", "leggings", "boots"}) {
            Item sift = item("thefict:sift_gold_" + piece);
            Item diamond = item("minecraft:diamond_" + piece);
            Item netherite = item("minecraft:netherite_" + piece);
            for (Item base : new Item[]{diamond, netherite}) {
                test.assertTrue(smith(test, template, new ItemStack(base), ingot).is(sift),
                        base + " should upgrade to " + sift);
            }
            test.assertTrue(smith(test, netheriteTemplate, new ItemStack(sift), Items.NETHERITE_INGOT).is(netherite),
                    sift + " should turn into " + netherite);
            test.assertTrue(smith(test, netheriteTemplate, new ItemStack(diamond), ingot).isEmpty(),
                    "The netherite template must no longer make " + sift);
        }
        ItemStack used = new ItemStack(Items.DIAMOND_PICKAXE);
        used.setDamageValue(40);
        test.assertTrue(smith(test, template, used, ingot).getDamageValue() == 40,
                "Upgrading should keep the item's data");
        test.succeed();
    }

    @GameTest(template = "sift_test_floor")
    public static void monarchDropsTwoUpgradeTemplates(GameTestHelper test) {
        SiftMob monarch = test.spawnWithNoFreeWill(SiftEntities.type(SiftSpecies.MONARCH), new BlockPos(2, 2, 2));
        var player = test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var params = new LootParams.Builder(test.getLevel())
                .withParameter(LootContextParams.THIS_ENTITY, monarch)
                .withParameter(LootContextParams.ORIGIN, monarch.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, test.getLevel().damageSources().playerAttack(player))
                .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                .create(LootContextParamSets.ENTITY);
        Item template = item("thefict:sift_gold_upgrade_smithing_template");
        int dropped = test.getLevel().getServer().reloadableRegistries().getLootTable(monarch.getLootTable())
                .getRandomItems(params).stream().filter(stack -> stack.is(template))
                .mapToInt(ItemStack::getCount).sum();
        monarch.discard();
        test.assertTrue(dropped == 2, "The Monarch should drop 2 Sift Gold templates, got " + dropped);
        test.succeed();
    }

    private static Item item(String id) {
        Item found = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (found == Items.AIR) {
            throw new IllegalStateException("Unknown item " + id);
        }
        return found;
    }

    private static ItemStack smith(GameTestHelper test, Item template, ItemStack base, Item addition) {
        var input = new net.minecraft.world.item.crafting.SmithingRecipeInput(
                new ItemStack(template), base, new ItemStack(addition));
        return test.getLevel().getServer().getRecipeManager()
                .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMITHING, input, test.getLevel())
                .map(recipe -> recipe.value().assemble(input, test.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    /** No block drops Cobblestone or Stone any more; grass, plants and fossils have their own drops. */
    @GameTest(template = "sift_test_floor")
    public static void blocksDropWhatFitsThem(GameTestHelper test) {
        BlockPos pos = new BlockPos(1, 2, 1);
        var at = test.absolutePos(pos);
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        List<String> wrong = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            var key = BuiltInRegistries.BLOCK.getKey(block);
            if (key.getNamespace().equals(TheFict.MODID) && !(block instanceof LiquidBlock)) {
                for (ItemStack drop : Block.getDrops(block.defaultBlockState(), test.getLevel(), at, null, null, pickaxe)) {
                    if (drop.is(Items.COBBLESTONE) || drop.is(Items.STONE)) {
                        wrong.add(key.getPath());
                    }
                }
            }
        }
        test.assertTrue(wrong.isEmpty(), "Still dropping cobblestone: " + wrong);
        assertDrops(test, "lullaby_hill_rock", Items.AIR, "thefict:lullaby_hill_rock");
        assertDrops(test, "sift_yellow_flower", Items.AIR, "thefict:sift_yellow_flower");
        assertDrops(test, "lullaby_pink_grass", Items.AIR, "thefict:lullaby_soil");
        assertDrops(test, "sift_blue_grass", Items.AIR, null);
        assertDrops(test, "sift_blue_grass", Items.SHEARS, "thefict:sift_blue_grass");
        assertDrops(test, "huskland_fossil", Items.AIR, "minecraft:bone");
        test.succeed();
    }

    /** In 1.21 enchanting, anvils and trims go by item tags, so Sift Gold gear must carry them. */
    @GameTest(template = "sift_test_floor")
    public static void siftGoldGearTakesItsEnchantmentsAndTrims(GameTestHelper test) {
        var tags = new java.util.LinkedHashMap<String, net.minecraft.tags.TagKey<Item>>();
        tags.put("sift_gold_pickaxe", net.minecraft.tags.ItemTags.MINING_ENCHANTABLE);
        tags.put("sift_gold_axe", net.minecraft.tags.ItemTags.SHARP_WEAPON_ENCHANTABLE);
        tags.put("sift_gold_shovel", net.minecraft.tags.ItemTags.MINING_LOOT_ENCHANTABLE);
        tags.put("sift_gold_hoe", net.minecraft.tags.ItemTags.DURABILITY_ENCHANTABLE);
        tags.put("sift_gold_helmet", net.minecraft.tags.ItemTags.HEAD_ARMOR_ENCHANTABLE);
        tags.put("sift_gold_chestplate", net.minecraft.tags.ItemTags.CHEST_ARMOR_ENCHANTABLE);
        tags.put("sift_gold_leggings", net.minecraft.tags.ItemTags.TRIMMABLE_ARMOR);
        tags.put("sift_gold_boots", net.minecraft.tags.ItemTags.FOOT_ARMOR_ENCHANTABLE);
        tags.forEach((id, tag) -> test.assertTrue(new ItemStack(item("thefict:" + id)).is(tag), id + " is not in " + tag.location()));
        test.assertTrue(new ItemStack(item("thefict:sift_gold_ingot")).is(net.minecraft.tags.ItemTags.BEACON_PAYMENT_ITEMS),
                "Sift Gold ingots should pay a beacon");
        test.succeed();
    }

    /** The growth blocks are full cubes: they must be solid, not walk-through plants. */
    @GameTest(template = "sift_test_floor")
    public static void growthBlocksAreSolid(GameTestHelper test) {
        for (String id : new String[]{"coral_growth", "bright_coral_growth", "dry_healthy_sculk_growth", "siftslate_growth"}) {
            var block = BuiltInRegistries.BLOCK.get(TheFict.id(id));
            var state = block.defaultBlockState();
            test.assertTrue(!(block instanceof SiftPlantBlock) && !state.canBeReplaced()
                    && state.isCollisionShapeFullBlock(test.getLevel(), test.absolutePos(new BlockPos(1, 2, 1))),
                    id + " should be a solid block");
        }
        assertDrops(test, "siftslate_growth", Items.AIR, "thefict:cobbled_siftslate");
        assertDrops(test, "coral_growth", Items.AIR, "thefict:coral_growth");
        test.succeed();
    }

    private static void assertDrops(GameTestHelper test, String block, Item tool, String expected) {
        var state = item("thefict:" + block) instanceof net.minecraft.world.item.BlockItem blockItem
                ? blockItem.getBlock().defaultBlockState() : null;
        test.assertTrue(state != null, block + " has no block item");
        var drops = Block.getDrops(state, test.getLevel(), test.absolutePos(new BlockPos(1, 2, 1)), null, null,
                new ItemStack(tool));
        boolean ok = expected == null ? drops.isEmpty()
                : !drops.isEmpty() && drops.stream().allMatch(stack -> stack.is(item(expected)));
        test.assertTrue(ok, block + " with " + tool + " dropped " + drops + ", expected " + expected);
    }

    @GameTest(template = "sift_test_floor")
    public static void signsUseTheVanillaSignBlockEntity(GameTestHelper test) {
        for (String wood : new String[]{"ash_willow", "overgrown_willow", "meadow_blue"}) {
            BlockPos pos = new BlockPos(1, 2, 1);
            var sign = BuiltInRegistries.BLOCK.get(TheFict.id(wood + "_sign"));
            test.setBlock(pos, sign);
            test.assertTrue(test.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SignBlockEntity,
                    wood + " sign has no sign block entity");
        }
        test.succeed();
    }
}
