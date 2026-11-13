package com.redondoguibi.fict;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.NoteBlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

final class SiftPortals {
    static final ResourceKey<Level> SIFT = ResourceKey.create(Registries.DIMENSION, TheFict.id("the_sift"));
    private static final int NOTE_WINDOW = 120;
    private static final int NOTE_BLOCKS = 8;
    private static final int SCALE = 5;
    private static final int CHECK_INTERVAL = 10;
    private static final SavedData.Factory<Links> LINKS = new SavedData.Factory<>(Links::new, Links::load);

    private SiftPortals() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SiftPortals::onNote);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SiftPortals::onBreak);
        NeoForge.EVENT_BUS.addListener(SiftPortals::checkPortals);
    }

    private static Links links(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(LINKS, "thefict_sift_portals");
    }

    private static void onNote(NoteBlockEvent.Play event) {
        if (!(event.getLevel() instanceof ServerLevel overworld) || overworld.dimension() != Level.OVERWORLD) {
            return;
        }
        ServerLevel sift = overworld.getServer().getLevel(SIFT);
        if (sift == null) {
            return;
        }
        var structures = overworld.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var city = structures.get(BuiltinStructures.ANCIENT_CITY);
        if (city == null) {
            return;
        }
        var start = overworld.structureManager().getStructureAt(event.getPos(), city);
        if (!start.isValid() || !(start.getPieces().getFirst() instanceof PoolElementStructurePiece center)) {
            return;
        }
        Rotation rotation = center.getRotation();
        Gate gate = Gate.overworld(center.getPosition().offset(new BlockPos(13, 18, 20).rotate(rotation)),
                rotation.rotate(Direction.WEST));
        List<BlockPos> notes = gate.notes();
        int note = notes.indexOf(event.getPos());
        if (note == -1) {
            return;
        }
        Links data = links(overworld);
        Link previous = data.byOrigin.get(gate.base());
        if (previous != null && previous.active) {
            return;
        }
        if (!notesPresent(overworld, notes) || !frameIntact(overworld, gate)) {
            data.notes.remove(gate.base());
            return;
        }
        long now = overworld.getGameTime();
        Map<BlockPos, Long> recent = data.notes.computeIfAbsent(gate.base(), pos -> new HashMap<>());
        recent.values().removeIf(tick -> now - tick > NOTE_WINDOW);
        recent.put(event.getPos(), now);
        if (recent.size() != NOTE_BLOCKS || !gate.inside().allMatch(pos -> overworld.isEmptyBlock(pos)
                || overworld.getBlockState(pos).is(SiftBlocks.PORTAL.get()))) {
            return;
        }
        Link link = previous;
        if (link == null) {
            link = new Link(gate, generateReturnGate(sift, gate));
            data.add(link);
        }
        setOpen(overworld, gate, true);
        link.active = true;
        spawnSinger(sift, link);
        data.setDirty();
        data.notes.remove(gate.base());
        overworld.playSound(null, gate.base(), SiftSounds.get("the_sift_portal_open"), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    private static void spawnSinger(ServerLevel level, Link link) {
        if (link.singerSpawned) {
            return;
        }
        SiftMob singer = SiftEntities.type(SiftSpecies.SINGER).create(level);
        if (singer == null) {
            return;
        }
        Gate gate = link.returnGate;
        BlockPos perch = gate.at(2, 0).relative(gate.front().getOpposite(), 2);
        Vec3 feet = Vec3.atBottomCenterOf(perch);
        singer.moveTo(feet.x, feet.y, feet.z, gate.front().toYRot(), 0);
        singer.bindToPortal(perch);
        if (level.addFreshEntity(singer)) {
            singer.triggerAnim("movement", "appear");
            link.singerSpawned = true;
        }
    }

    private static boolean notesPresent(ServerLevel level, List<BlockPos> notes) {
        return notes.stream().allMatch(pos -> level.getBlockState(pos).is(Blocks.NOTE_BLOCK));
    }

    private static boolean frameIntact(ServerLevel level, Gate gate) {
        // The three vanilla city centers share a 22 by 8 frame with one missing top block.
        for (int offset = -10; offset <= 11; offset++) {
            if (!level.getBlockState(gate.at(offset, -1)).is(Blocks.REINFORCED_DEEPSLATE)
                    || (offset != 0 && !level.getBlockState(gate.at(offset, 6)).is(Blocks.REINFORCED_DEEPSLATE))) {
                return false;
            }
        }
        for (int y = 0; y < 6; y++) {
            if (!level.getBlockState(gate.at(-10, y)).is(Blocks.REINFORCED_DEEPSLATE)
                    || !level.getBlockState(gate.at(11, y)).is(Blocks.REINFORCED_DEEPSLATE)) {
                return false;
            }
        }
        return true;
    }

    private static Gate generateReturnGate(ServerLevel sift, Gate origin) {
        int x = Math.floorDiv(origin.base().getX(), SCALE);
        int z = Math.floorDiv(origin.base().getZ(), SCALE);
        sift.getChunkAt(new BlockPos(x, 0, z));
        int y = sift.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        Gate gate = new Gate(new BlockPos(x, y, z), origin.front(), -2, 2, 5);
        // Place a floor that works above water or on uneven terrain. Keep arrival clear on both sides.
        for (int offset = -3; offset <= 3; offset++) {
            for (int depth = -3; depth <= 3; depth++) {
                BlockPos floor = gate.at(offset, -1).relative(gate.front(), depth);
                sift.setBlock(floor, SiftBlocks.SIFTSLATE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int clearance = 1; clearance <= 3; clearance++) {
                    sift.setBlock(floor.above(clearance), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        var frame = SiftBlocks.REINFORCED_SIFTSLATE.get().defaultBlockState();
        for (int offset = -3; offset <= 3; offset++) {
            sift.setBlock(gate.at(offset, -1), frame, Block.UPDATE_ALL);
            sift.setBlock(gate.at(offset, 5), frame, Block.UPDATE_ALL);
        }
        for (int row = 0; row < 5; row++) {
            sift.setBlock(gate.at(-3, row), frame, Block.UPDATE_ALL);
            sift.setBlock(gate.at(3, row), frame, Block.UPDATE_ALL);
        }
        setOpen(sift, gate, true);
        return gate;
    }

    private static void setOpen(ServerLevel level, Gate gate, boolean open) {
        var portal = SiftBlocks.PORTAL.get();
        var state = open ? portal.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, gate.across().getAxis())
                : Blocks.AIR.defaultBlockState();
        gate.inside().filter(pos -> open || level.getBlockState(pos).is(portal))
                .forEach(pos -> level.setBlock(pos, state, Block.UPDATE_ALL));
    }

    private static void checkPortals(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        long now = overworld.getGameTime();
        if (now % CHECK_INTERVAL != 0) {
            return;
        }
        Links data = links(overworld);
        data.notes.values().removeIf(times -> times.values().stream().allMatch(tick -> now - tick > NOTE_WINDOW));
        for (Link link : data.byOrigin.values()) {
            Gate origin = link.origin;
            if (link.active && origin.allChunksLoaded(overworld)
                    && (!notesPresent(overworld, origin.notes()) || !frameIntact(overworld, origin))) {
                close(overworld, data, link);
            }
        }
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD
                || !event.getState().is(Blocks.NOTE_BLOCK)) {
            return;
        }
        Links data = links(level);
        Link link = data.cityNotes.get(event.getPos());
        if (link != null && link.active) {
            close(level, data, link);
        }
        data.notes.values().removeIf(times -> times.containsKey(event.getPos()));
    }

    private static void close(ServerLevel overworld, Links data, Link link) {
        setOpen(overworld, link.origin, false);
        link.active = false;
        data.setDirty();
        overworld.playSound(null, link.origin.base(), SiftSounds.get("the_sift_portal_close"), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    static DimensionTransition destination(ServerLevel source, Entity entity, BlockPos entry) {
        boolean returning = source.dimension() == SIFT;
        if (!returning && source.dimension() != Level.OVERWORLD) {
            return null;
        }
        Links data = links(source);
        Link link = (returning ? data.siftBlocks : data.cityBlocks).get(entry);
        if (link == null || (!returning && !link.active)) {
            return null;
        }
        if (!returning && (!notesPresent(source, link.origin.notes()) || !frameIntact(source, link.origin))) {
            close(source, data, link);
            return null;
        }
        ServerLevel level = source.getServer().getLevel(returning ? Level.OVERWORLD : SIFT);
        if (level == null) {
            return null;
        }
        Gate gate = returning ? link.origin : link.returnGate;
        Vec3 landing = safeLanding(level, entity, gate);
        if (landing == null) {
            return new DimensionTransition(level, entity, DimensionTransition.PLACE_PORTAL_TICKET);
        }
        return new DimensionTransition(level, landing, Vec3.ZERO, gate.front().toYRot(), entity.getXRot(),
                DimensionTransition.PLACE_PORTAL_TICKET);
    }

    private static Vec3 safeLanding(ServerLevel level, Entity entity, Gate gate) {
        for (int depth : new int[]{1, 2, 3, -1, -2, -3, 0}) {
            for (int height : new int[]{0, -1, 1, -2, 2, 3}) {
                for (int offset : new int[]{0, -1, 1, -2, 2, -3, 3}) {
                    BlockPos feet = gate.at(offset, height).relative(gate.front(), depth);
                    level.getChunkAt(feet);
                    if (!level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                            || level.getBlockState(feet).is(SiftBlocks.PORTAL.get())
                            || !level.getFluidState(feet).isEmpty()) {
                        continue;
                    }
                    Vec3 landing = Vec3.atBottomCenterOf(feet);
                    if (level.noCollision(entity, entity.getBoundingBox().move(landing.subtract(entity.position())))) {
                        return landing;
                    }
                }
            }
        }
        return null;
    }

    private record Gate(BlockPos base, Direction front, int left, int right, int height) {
        static Gate overworld(BlockPos base, Direction front) {
            return new Gate(base, front, -9, 10, 6);
        }

        Direction across() {
            return front.getCounterClockWise();
        }

        BlockPos at(int offset, int y) {
            return base.relative(across(), offset).above(y);
        }

        Stream<BlockPos> inside() {
            return IntStream.rangeClosed(left, right).boxed()
                    .flatMap(offset -> IntStream.range(0, height).mapToObj(y -> at(offset, y)));
        }

        List<BlockPos> notes() {
            return IntStream.range(-3, -3 + NOTE_BLOCKS).mapToObj(i -> at(i, -1).relative(front, 2)).toList();
        }

        boolean allChunksLoaded(ServerLevel level) {
            return level.hasChunkAt(at(left - 1, 0)) && level.hasChunkAt(at(right + 1, 0))
                    && notes().stream().allMatch(level::hasChunkAt);
        }
    }

    private static final class Link {
        private final Gate origin;
        private final Gate returnGate;
        private boolean active;
        private boolean singerSpawned;

        private Link(Gate origin, Gate returnGate) {
            this.origin = origin;
            this.returnGate = returnGate;
        }
    }

    private static final class Links extends SavedData {
        private final Map<BlockPos, Link> byOrigin = new HashMap<>();
        private final Map<BlockPos, Link> cityBlocks = new HashMap<>();
        private final Map<BlockPos, Link> cityNotes = new HashMap<>();
        private final Map<BlockPos, Link> siftBlocks = new HashMap<>();
        private final Map<BlockPos, Map<BlockPos, Long>> notes = new HashMap<>();

        private void add(Link link) {
            byOrigin.put(link.origin.base(), link);
            link.origin.inside().forEach(pos -> cityBlocks.put(pos, link));
            link.origin.notes().forEach(pos -> cityNotes.put(pos, link));
            link.returnGate.inside().forEach(pos -> siftBlocks.put(pos, link));
        }

        private static Links load(CompoundTag tag, HolderLookup.Provider registries) {
            Links data = new Links();
            ListTag entries = tag.getList("links", Tag.TAG_COMPOUND);
            for (int i = 0; i < entries.size(); i++) {
                CompoundTag entry = entries.getCompound(i);
                Direction front = Direction.from2DDataValue(entry.getByte("front"));
                Gate origin = Gate.overworld(BlockPos.of(entry.getLong("origin")), front);
                Gate returnGate = new Gate(BlockPos.of(entry.getLong("return")), front, -2, 2, 5);
                Link link = new Link(origin, returnGate);
                link.active = entry.getBoolean("active");
                link.singerSpawned = entry.getBoolean("singerSpawned");
                data.add(link);
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag entries = new ListTag();
            for (Link link : byOrigin.values()) {
                CompoundTag entry = new CompoundTag();
                entry.putLong("origin", link.origin.base().asLong());
                entry.putLong("return", link.returnGate.base().asLong());
                entry.putByte("front", (byte) link.origin.front().get2DDataValue());
                entry.putBoolean("active", link.active);
                entry.putBoolean("singerSpawned", link.singerSpawned);
                entries.add(entry);
            }
            tag.put("links", entries);
            return tag;
        }
    }
}
