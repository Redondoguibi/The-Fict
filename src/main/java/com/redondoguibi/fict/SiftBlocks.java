package com.redondoguibi.fict;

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
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

final class SiftBlocks {
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheFict.MODID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheFict.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TheFict.MODID);

    static final DeferredBlock<Block> REACTION_STONE = solid("ichor_reaction_stone", Blocks.STONE);
    static final DeferredBlock<Block> REINFORCED_SIFTSLATE = solid("reinforced_siftslate", Blocks.DEEPSLATE);
    static final DeferredBlock<Block> SOUL_BLOCK = block("soul_block",
            () -> new Block(Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).lightLevel(state -> 9)));
    static final DeferredBlock<EchoStatueBlock> STATUE = block("echo_golem_statue", EchoStatueBlock::new);
    static final DeferredBlock<Block> SIFTSLATE = solid("siftslate", Blocks.DEEPSLATE);
    static final DeferredBlock<SiftPortalBlock> PORTAL = BLOCKS.register("sift_portal", SiftPortalBlock::new);

    static {
        registerSolids(Blocks.STONE, """
                meadow_ochre_stone huskland_blue_stone huskland_blue_stone_cracked huskland_orange_stone
                huskland_red_stone huskland_fossil huskland_husk_bone lullaby_cliff_rock lullaby_hill_rock
                lullaby_pale_stone sift_rubble sonorous_deepslate chiseled_siftslate
                healthy_sculk_cartilage healthy_sculk_pores
                """);
        registerSolids(Blocks.DIRT, """
                meadow_coral_ground meadow_pink_soil meadow_teal_grass coral_soil huskland_sediment
                lullaby_green_grass lullaby_pink_grass lullaby_moss lullaby_soil
                """);
        registerSolids(Blocks.SCULK, "lullaby_sculk lullaby_sculk_vein meadow_red_sculk healthy_sculk dry_healthy_sculk");
        solid("huskland_sand", Blocks.SAND);
        solid("sift_gold_block", Blocks.GOLD_BLOCK);
        solid("sift_gold_raw_block", Blocks.RAW_GOLD_BLOCK);
        for (String id : new String[]{"sift_gold_ore", "sift_gold_ore_deepslate"}) {
            block(id, () -> new DropExperienceBlock(ConstantInt.of(0), Properties.ofFullCopy(Blocks.DEEPSLATE_GOLD_ORE)));
        }
        block("lullaby_luminous_stone", () -> new Block(Properties.ofFullCopy(Blocks.STONE).lightLevel(state -> 11)));
        registerMasonry("cobbled_siftslate", "cobbled_siftslate", Blocks.COBBLED_DEEPSLATE);
        registerMasonry("siftslate_bricks", "siftslate_brick", Blocks.DEEPSLATE_BRICKS);
        registerFlora("""
                blue_saucer_bloom green_saucer_bloom bright_coral_bush bright_coral_growth coral_bush coral_growth
                dry_healthy_sculk_growth dry_healthy_sculk_sprouts healthy_sculk_cartilage_sprout healthy_sculk_sprouts
                lullaby_white_flower overgrown_chard overgrown_fronds overgrown_hanging_roots overgrown_stalks
                sculkflower sift_blue_grass sift_coral_sprout sift_glow_grass sift_green_flower
                sift_hills_fungus sift_hills_sculk_sprouts sift_orange_reed sift_pale_blue_flower sift_pink_flower
                sift_tall_blue_grass sift_yellow_flower siftslate_growth siftslate_hanging_roots siftslate_stalks
                sunburst_plant whisperbloom
                """);
        block("sift_hanging_blue_vines", () -> new SiftPlantBlock(true));
        block("meadow_blue_log", () -> new RotatedPillarBlock(Properties.ofFullCopy(Blocks.OAK_LOG)));
        block("meadow_blue_foliage", () -> new LeavesBlock(Properties.ofFullCopy(Blocks.OAK_LEAVES)));
        block("ichor_glass", () -> new TransparentBlock(Properties.ofFullCopy(Blocks.GLASS)));
        block("ichor_glass_pane", () -> new IronBarsBlock(Properties.ofFullCopy(Blocks.GLASS_PANE)));
        registerWillow("ash_willow", "humbler_huskland_trees");
        registerWillow("overgrown_willow", "lullaby_hills_trees");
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
    }

    static <T extends Block> DeferredBlock<T> block(String id, Supplier<T> factory) {
        DeferredBlock<T> block = BLOCKS.register(id, factory);
        ITEMS.registerSimpleBlockItem(block, new Item.Properties());
        return block;
    }

    private static DeferredBlock<Block> solid(String id, Block base) {
        return block(id, () -> new Block(Properties.ofFullCopy(base)));
    }

    private static void registerSolids(Block base, String ids) {
        for (String id : ids.strip().split("\\s+")) {
            solid(id, base);
        }
    }

    private static void registerMasonry(String fullId, String prefix, Block base) {
        var full = solid(fullId, base);
        block(prefix + "_slab", () -> new SlabBlock(Properties.ofFullCopy(base)));
        block(prefix + "_stairs", () -> new StairBlock(full.get().defaultBlockState(), Properties.ofFullCopy(base)));
        block(prefix + "_wall", () -> new WallBlock(Properties.ofFullCopy(base)));
    }

    private static void registerFlora(String ids) {
        for (String id : ids.strip().split("\\s+")) {
            block(id, SiftPlantBlock::new);
        }
    }

    private static void registerWillow(String wood, String treeFeature) {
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
        block(wood + "_foliage", () -> new LeavesBlock(Properties.ofFullCopy(Blocks.OAK_LEAVES)));
        var grower = new TreeGrower(TheFict.id(wood).toString(), Optional.empty(),
                Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, TheFict.id(treeFeature))), Optional.empty());
        block(wood + "_sapling", () -> new SaplingBlock(grower, Properties.ofFullCopy(Blocks.OAK_SAPLING)) {
            @Override
            protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
                return ground.isFaceSturdy(level, pos, Direction.UP) || super.mayPlaceOn(ground, level, pos);
            }
        });
        registerFlora(wood + "_vines");
    }
}
