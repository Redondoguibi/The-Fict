package com.redondoguibi.fict;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

final class SiftBlocks {
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheFict.MODID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheFict.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TheFict.MODID);

    private static final Map<String, DeferredBlock<Block>> SOLIDS = new HashMap<>();
    private static final List<DeferredBlock<? extends Block>> SIGNS = new ArrayList<>();
    static final List<WoodType> WOOD_TYPES = new ArrayList<>();
    static final DeferredBlock<Block> REINFORCED_SIFTSLATE = solid("reinforced_siftslate", Blocks.DEEPSLATE);
    static final DeferredBlock<Block> SOUL_BLOCK = block("soul_block",
            () -> new Block(Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).lightLevel(state -> 9)));
    static final DeferredBlock<EchoStatueBlock> STATUE = block("echo_golem_statue", EchoStatueBlock::new);
    static final DeferredBlock<SiftMonarchPerchBlock> MONARCH_PERCH =
            BLOCKS.register("monarch_perch", SiftMonarchPerchBlock::new);
    static final DeferredBlock<Block> SIFTSLATE = solid("siftslate", Blocks.DEEPSLATE);
    static final DeferredBlock<SiftPortalBlock> PORTAL = BLOCKS.register("sift_portal", SiftPortalBlock::new);

    static {
        registerSolids(Blocks.STONE, """
                meadow_ochre_stone huskland_blue_stone huskland_orange_stone
                huskland_red_stone huskland_fossil huskland_husk_bone lullaby_cliff_rock lullaby_hill_rock
                lullaby_pale_stone sift_rubble chiseled_siftslate
                healthy_sculk_cartilage healthy_sculk_pores
                """);
        registerSolids(Blocks.DIRT, """
                meadow_coral_ground meadow_pink_soil meadow_teal_grass coral_soil huskland_sediment
                lullaby_green_grass lullaby_pink_grass lullaby_moss lullaby_soil
                """);
        registerSolids(Blocks.SCULK, "lullaby_sculk lullaby_sculk_vein meadow_red_sculk healthy_sculk dry_healthy_sculk");
        // The "growth" blocks are full cubes (coral overgrowth, sculk and siftslate topped with growth):
        // solid blocks, not walk-through plants.
        registerSolids(Blocks.MOSS_BLOCK, "coral_growth bright_coral_growth");
        solid("dry_healthy_sculk_growth", Blocks.SCULK);
        solid("siftslate_growth", Blocks.DEEPSLATE);
        solid("huskland_sand", Blocks.SAND);
        solid("sift_gold_block", Blocks.GOLD_BLOCK);
        solid("sift_gold_raw_block", Blocks.RAW_GOLD_BLOCK);
        // One Sift Gold ore per biome stone (assets and worldgen: build_sift_block_families.py).
        for (String id : new String[]{"sift_gold_ore", "sift_gold_ore_deepslate",
                "meadow_ochre_stone_sift_gold_ore", "huskland_blue_stone_sift_gold_ore",
                "huskland_orange_stone_sift_gold_ore", "huskland_red_stone_sift_gold_ore",
                "huskland_sandstone_sift_gold_ore", "lullaby_cliff_rock_sift_gold_ore",
                "lullaby_hill_rock_sift_gold_ore", "lullaby_pale_stone_sift_gold_ore"}) {
            block(id, () -> new DropExperienceBlock(ConstantInt.of(0), Properties.ofFullCopy(Blocks.DEEPSLATE_GOLD_ORE)));
        }
        block("lullaby_luminous_stone", () -> new Block(Properties.ofFullCopy(Blocks.STONE).lightLevel(state -> 11)));
        registerMasonry("cobbled_siftslate", "cobbled_siftslate", Blocks.COBBLED_DEEPSLATE);
        registerMasonry("siftslate_bricks", "siftslate_brick", Blocks.DEEPSLATE_BRICKS);
        // Building families (assets and recipes: scripts/build_sift_block_families.py).
        for (String stone : new String[]{"meadow_ochre_stone", "huskland_blue_stone", "huskland_red_stone",
                "huskland_orange_stone", "lullaby_cliff_rock", "lullaby_pale_stone"}) {
            registerCuts(SOLIDS.get(stone), stone, Blocks.STONE, true, true, true);
        }
        for (String stone : new String[]{"meadow_ochre_stone", "huskland_blue_stone", "lullaby_cliff_rock",
                "lullaby_pale_stone"}) {
            registerMasonry(stone + "_bricks", stone + "_brick", Blocks.STONE_BRICKS);
        }
        registerMasonry("polished_siftslate", "polished_siftslate", Blocks.POLISHED_DEEPSLATE);
        registerMasonry("siftslate_tiles", "siftslate_tile", Blocks.DEEPSLATE_TILES);
        solid("cracked_siftslate_bricks", Blocks.CRACKED_DEEPSLATE_BRICKS);
        registerMasonry("huskland_sandstone", "huskland_sandstone", Blocks.SANDSTONE);
        registerCuts(solid("smooth_huskland_sandstone", Blocks.SMOOTH_SANDSTONE), "smooth_huskland_sandstone",
                Blocks.SMOOTH_SANDSTONE, true, true, false);
        registerCuts(solid("cut_huskland_sandstone", Blocks.CUT_SANDSTONE), "cut_huskland_sandstone",
                Blocks.CUT_SANDSTONE, true, false, false);
        solid("chiseled_huskland_sandstone", Blocks.CHISELED_SANDSTONE);
        registerFlora("""
                blue_saucer_bloom green_saucer_bloom bright_coral_bush coral_bush
                dry_healthy_sculk_sprouts healthy_sculk_cartilage_sprout healthy_sculk_sprouts
                lullaby_white_flower lullaby_white_grass lullaby_purple_grass overgrown_chard overgrown_fronds overgrown_hanging_roots overgrown_stalks
                sculkflower sift_blue_grass sift_coral_sprout sift_glow_grass sift_green_flower
                sift_hills_fungus sift_hills_sculk_sprouts sift_orange_reed sift_pale_blue_flower sift_pink_flower
                sift_tall_blue_grass sift_yellow_flower siftslate_hanging_roots siftslate_stalks
                sunburst_plant whisperbloom
                """);
        block("sift_hanging_blue_vines", () -> new SiftPlantBlock(true));
        registerWood("meadow_blue", "singers_meadow_trees", false);
        block("meadow_blue_foliage", () -> new LeavesBlock(Properties.ofFullCopy(Blocks.OAK_LEAVES)));
        block("ichor_glass", () -> new TransparentBlock(Properties.ofFullCopy(Blocks.GLASS)));
        block("ichor_glass_pane", () -> new IronBarsBlock(Properties.ofFullCopy(Blocks.GLASS_PANE)));
        registerWood("ash_willow", "humbler_huskland_trees", true);
        registerWood("overgrown_willow", "lullaby_hills_trees", true);
        TABS.register("the_fict", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.thefict"))
                .icon(() -> SOUL_BLOCK.get().asItem().getDefaultInstance())
                .displayItems((params, output) -> {
                    for (var item : ITEMS.getEntries()) {
                        output.accept(item.get());
                    }
                }).build());
    }

    private SiftBlocks() {}

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        // Our signs use the vanilla sign block entity (text, editing, rendering).
        bus.addListener((BlockEntityTypeAddBlocksEvent event) -> event.modify(BlockEntityType.SIGN,
                SIGNS.stream().map(DeferredBlock::get).toArray(Block[]::new)));
    }

    static <T extends Block> DeferredBlock<T> block(String id, Supplier<T> factory) {
        DeferredBlock<T> block = BLOCKS.register(id, factory);
        ITEMS.registerSimpleBlockItem(block, new Item.Properties());
        return block;
    }

    private static DeferredBlock<Block> solid(String id, Block base) {
        DeferredBlock<Block> block = block(id, () -> new Block(Properties.ofFullCopy(base)));
        SOLIDS.put(id, block);
        return block;
    }

    private static void registerSolids(Block base, String ids) {
        for (String id : ids.strip().split("\\s+")) {
            solid(id, base);
        }
    }

    private static void registerMasonry(String fullId, String prefix, Block base) {
        registerCuts(solid(fullId, base), prefix, base, true, true, true);
    }

    private static void registerCuts(DeferredBlock<Block> full, String prefix, Block base,
                                     boolean slab, boolean stairs, boolean wall) {
        if (slab) {
            block(prefix + "_slab", () -> new SlabBlock(Properties.ofFullCopy(base)));
        }
        if (stairs) {
            block(prefix + "_stairs", () -> new StairBlock(full.get().defaultBlockState(), Properties.ofFullCopy(base)));
        }
        if (wall) {
            block(prefix + "_wall", () -> new WallBlock(Properties.ofFullCopy(base).forceSolidOn()));
        }
    }

    private static void registerFlora(String ids) {
        for (String id : ids.strip().split("\\s+")) {
            block(id, SiftPlantBlock::new);
        }
    }

    private static void registerWood(String wood, String treeFeature, boolean foliageAndVines) {
        WoodType type = WoodType.register(new WoodType(TheFict.MODID + ":" + wood, BlockSetType.OAK));
        WOOD_TYPES.add(type);
        for (String suffix : new String[]{"_log", "_wood"}) {
            var stripped = block("stripped_" + wood + suffix, () -> new RotatedPillarBlock(Properties.ofFullCopy(Blocks.OAK_LOG)));
            block(wood + suffix, () -> new RotatedPillarBlock(Properties.ofFullCopy(Blocks.OAK_LOG)) {
                @Override
                public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
                    if (ability == ItemAbilities.AXE_STRIP && context.getItemInHand().canPerformAction(ability)) {
                        return stripped.get().withPropertiesOf(state);
                    }
                    return super.getToolModifiedState(state, context, ability, simulate);
                }
            });
        }
        var planks = solid(wood + "_planks", Blocks.OAK_PLANKS);
        block(wood + "_slab", () -> new SlabBlock(Properties.ofFullCopy(Blocks.OAK_SLAB)));
        block(wood + "_stairs", () -> new StairBlock(planks.get().defaultBlockState(), Properties.ofFullCopy(Blocks.OAK_STAIRS)));
        block(wood + "_fence", () -> new FenceBlock(Properties.ofFullCopy(Blocks.OAK_FENCE)));
        block(wood + "_fence_gate", () -> new FenceGateBlock(WoodType.OAK, Properties.ofFullCopy(Blocks.OAK_FENCE_GATE)));
        block(wood + "_button", () -> new ButtonBlock(BlockSetType.OAK, 30, Properties.ofFullCopy(Blocks.OAK_BUTTON)));
        block(wood + "_pressure_plate", () -> new PressurePlateBlock(BlockSetType.OAK, Properties.ofFullCopy(Blocks.OAK_PRESSURE_PLATE)));
        block(wood + "_trapdoor", () -> new TrapDoorBlock(BlockSetType.OAK, Properties.ofFullCopy(Blocks.OAK_TRAPDOOR)));
        var door = BLOCKS.register(wood + "_door", () -> new DoorBlock(BlockSetType.OAK, Properties.ofFullCopy(Blocks.OAK_DOOR)));
        ITEMS.register(wood + "_door", () -> new DoubleHighBlockItem(door.get(), new Item.Properties()));
        var sign = BLOCKS.register(wood + "_sign", () -> new StandingSignBlock(type, Properties.ofFullCopy(Blocks.OAK_SIGN)));
        var wallSign = BLOCKS.register(wood + "_wall_sign",
                () -> new WallSignBlock(type, Properties.ofFullCopy(Blocks.OAK_WALL_SIGN).lootFrom(sign)));
        ITEMS.register(wood + "_sign", () -> new SignItem(new Item.Properties().stacksTo(16), sign.get(), wallSign.get()));
        SIGNS.add(sign);
        SIGNS.add(wallSign);
        if (foliageAndVines) {
            block(wood + "_foliage", () -> new LeavesBlock(Properties.ofFullCopy(Blocks.OAK_LEAVES)));
        }
        var grower = new TreeGrower(TheFict.id(wood).toString(), Optional.empty(),
                Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, TheFict.id(treeFeature))), Optional.empty());
        block(wood + "_sapling", () -> new SaplingBlock(grower, Properties.ofFullCopy(Blocks.OAK_SAPLING)) {
            @Override
            protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
                return ground.isFaceSturdy(level, pos, Direction.UP) || super.mayPlaceOn(ground, level, pos);
            }
        });
        if (foliageAndVines) {
            registerFlora(wood + "_vines");
        }
    }
}
