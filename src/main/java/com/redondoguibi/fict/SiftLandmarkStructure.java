package com.redondoguibi.fict;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class SiftLandmarkStructure extends Structure {
    private static final MapCodec<SiftLandmarkStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance), ResourceLocation.CODEC.fieldOf("template").forGetter(structure -> structure.template)
    ).apply(instance, SiftLandmarkStructure::new));
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, TheFict.MODID);
    private static final DeferredHolder<StructureType<?>, StructureType<SiftLandmarkStructure>> TYPE =
            TYPES.register("surface_landmark", () -> () -> CODEC);
    private final ResourceLocation template;

    private SiftLandmarkStructure(StructureSettings settings, ResourceLocation template) {
        super(settings);
        this.template = template;
    }

    static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        var manager = context.structureTemplateManager();
        var element = StructurePoolElement.single(template.toString()).apply(StructureTemplatePool.Projection.RIGID);
        if (manager.get(template).isEmpty()) {
            return Optional.empty();
        }
        Rotation rotation = Rotation.getRandom(context.random());
        var footprint = element.getBoundingBox(manager, BlockPos.ZERO, rotation);
        if (footprint.getXSpan() > 12 || footprint.getZSpan() > 12 || footprint.getYSpan() > 12) {
            return Optional.empty();
        }
        var chunk = context.chunkPos();
        var center = new BlockPos(chunk.getMiddleBlockX(), 0, chunk.getMiddleBlockZ());
        int centerY = context.chunkGenerator().getBaseHeight(center.getX(), center.getZ(), Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
        if (!context.validBiome().test(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(center.getX()),
                QuartPos.fromBlock(centerY), QuartPos.fromBlock(center.getZ()), context.randomState().sampler()))) {
            return Optional.empty();
        }
        BlockPos corner = center.offset(-(footprint.minX() + footprint.maxX()) / 2, 0,
                -(footprint.minZ() + footprint.maxZ()) / 2);
        int ground = findGround(context, corner, footprint);
        if (ground == Integer.MIN_VALUE) {
            return Optional.empty();
        }

        BlockPos origin = corner.atY(ground - 2);
        var bounds = element.getBoundingBox(manager, origin, rotation);
        var piece = new PoolElementStructurePiece(manager, element, origin, element.getGroundLevelDelta(),
                rotation, bounds, LiquidSettings.IGNORE_WATERLOGGING);
        return Optional.of(new GenerationStub(center.atY(ground), pieces -> pieces.addPiece(piece)));
    }

    private static int findGround(GenerationContext context, BlockPos corner, BoundingBox footprint) {
        var generator = context.chunkGenerator();
        var heightAccessor = context.heightAccessor();
        var state = context.randomState();
        int bottom = Integer.MAX_VALUE;
        int top = Integer.MIN_VALUE;
        for (int x = corner.getX() + footprint.minX(); x <= corner.getX() + footprint.maxX(); x++) {
            for (int z = corner.getZ() + footprint.minZ(); z <= corner.getZ() + footprint.maxZ(); z++) {
                int floor = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor, state);
                int surface = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, state);
                if (floor != surface || floor <= heightAccessor.getMinBuildHeight() + 2
                        || floor + footprint.getYSpan() >= heightAccessor.getMaxBuildHeight()) {
                    return Integer.MIN_VALUE;
                }
                bottom = Math.min(bottom, floor);
                top = Math.max(top, floor);
                if (top - bottom > 2) {
                    return Integer.MIN_VALUE;
                }
            }
        }
        return top;
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }
}
