package com.redondoguibi.fict;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

final class SiftFluids {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, TheFict.MODID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, TheFict.MODID);

    static final DeferredHolder<FluidType, FluidType> ICHOR_TYPE = TYPES.register("ichor", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid_type.thefict.ichor").motionScale(0.014)
                    .canSwim(true).canDrown(true).canConvertToSource(false).fallDistanceModifier(0)
                    .canExtinguish(false).lightLevel(6)));
    static final DeferredHolder<Fluid, FlowingFluid> ICHOR = FLUIDS.register("ichor",
            () -> new BaseFlowingFluid.Source(properties()));
    static final DeferredHolder<Fluid, FlowingFluid> FLOWING_ICHOR = FLUIDS.register("flowing_ichor",
            () -> new BaseFlowingFluid.Flowing(properties()));
    private static final DeferredItem<BucketItem> BUCKET =
            SiftBlocks.ITEMS.register("ichor_bucket", () -> new BucketItem(ICHOR.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    private static final DeferredBlock<IchorBlock> ICHOR_BLOCK =
            SiftBlocks.BLOCKS.register("ichor", IchorBlock::new);
    private static final TagKey<EntityType<?>> ICHOR_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, TheFict.id("ichor_immune"));
    private static final ResourceKey<DamageType> ICHOR_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, TheFict.id("ichor"));

    private SiftFluids() {}

    static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
    }

    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(ICHOR_TYPE, ICHOR, FLOWING_ICHOR)
                .bucket(BUCKET).block(ICHOR_BLOCK).slopeFindDistance(2).levelDecreasePerBlock(2)
                .tickRate(5).explosionResistance(100);
    }

    private static final class IchorBlock extends LiquidBlock {
        IchorBlock() {
            super(ICHOR.get(), Properties.ofFullCopy(Blocks.WATER).lightLevel(state -> 6));
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
            if (!reactWithNeighbor(level, pos)) {
                super.onPlace(state, level, pos, oldState, moving);
            }
        }

        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor,
                                       BlockPos neighborPos, boolean moving) {
            if (!reactWithNeighbor(level, pos)) {
                super.neighborChanged(state, level, pos, neighbor, neighborPos, moving);
            }
        }

        private boolean reactWithNeighbor(Level level, BlockPos pos) {
            if (level.isClientSide()) {
                return false;
            }
            for (Direction direction : Direction.values()) {
                var fluid = level.getFluidState(pos.relative(direction));
                if (fluid.is(FluidTags.WATER) || fluid.is(FluidTags.LAVA)) {
                    // Ichor meeting water or lava hardens into Siftslate, the Sift's bedrock-like stone.
                    level.setBlockAndUpdate(pos, SiftBlocks.SIFTSLATE.get().defaultBlockState());
                    level.levelEvent(1501, pos, 0);
                    return true;
                }
            }
            return false;
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (!(level instanceof ServerLevel server) || !entity.isAlive()
                    || entity.getFluidTypeHeight(ICHOR_TYPE.get()) <= 0) {
                return;
            }
            if (entity instanceof Boat boat) {
                server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, boat.getX(), boat.getY() + 0.4, boat.getZ(),
                        20, 0.45, 0.25, 0.45, 0.025);
                // No matching original Ichor burn audio in the authorized archive.
                boat.ejectPassengers();
                boat.discard();
            } else if (entity instanceof LivingEntity living && !living.isSpectator()
                    && !living.getType().is(ICHOR_IMMUNE) && living.tickCount % 20 == 0
                    && SiftConfig.get(SiftConfig.ICHOR_DAMAGES)) {
                if (living.hurt(server.damageSources().source(ICHOR_DAMAGE), 2)) {
                    server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, living.getX(), living.getY() + 0.5, living.getZ(),
                            6, 0.25, 0.35, 0.25, 0.01);
                }
            }
        }

        @Override
        public Optional<SoundEvent> getPickupSound() {
            return Optional.of(SoundEvents.BUCKET_FILL);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (!level.isEmptyBlock(pos.above())) {
                return;
            }
            // Magenta glow rising off the surface, in the fluid's own colour.
            if (random.nextInt(14) == 0) {
                level.addParticle(SiftParticles.ICHOR_GLOW.get(), pos.getX() + random.nextDouble(),
                        pos.getY() + 0.9, pos.getZ() + random.nextDouble(), 0, 0, 0);
            }
            if (random.nextInt(60) == 0) {
                level.addParticle(SiftParticles.ICHOR.get(), pos.getX() + random.nextDouble(),
                        pos.getY() + 0.95, pos.getZ() + random.nextDouble(), 0, 0.01, 0);
            }
            if (random.nextInt(900) == 0 && level.isEmptyBlock(pos.above())) {
                // No matching original Ichor bubbling audio in the authorized archive.
            }
        }
    }
}
