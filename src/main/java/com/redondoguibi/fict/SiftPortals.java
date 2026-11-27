package com.redondoguibi.fict;

import java.util.HashMap;
import java.util.HashSet;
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
import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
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
    private static final int NOTE_RANGE = 20;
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
        Gate gate = findGate(overworld, event.getPos());
        if (gate == null) {
            return;
        }
        Links data = links(overworld);
        Link previous = data.byOrigin.get(gate.base());
        if (previous != null && previous.active) {
            return;
        }
        if (!frameIntact(overworld, gate)) {
            data.notes.remove(gate.base());
            return;
        }
        long now = overworld.getGameTime();
        Map<BlockPos, Long> recent = data.notes.computeIfAbsent(gate.base(), pos -> new HashMap<>());
        recent.values().removeIf(tick -> now - tick > NOTE_WINDOW);
        recent.put(event.getPos().immutable(), now);
        // Only the complete eight-note rows that can open this Ancient City gate
        // use Mielon's original eight Sift notes. All other note blocks remain vanilla.
        int sound = portalNoteSound(portalNoteRowOf(overworld, event.getPos()), recent);
        if (sound > 0) {
            event.setCanceled(true); // Suppress the ordinary Minecraft note-block instrument.
            overworld.playSound(null, event.getPos(), SiftSounds.get("block.sonorous_deepslate.sound_" + sound),
                    SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        List<BlockPos> notes = melody(overworld, recent, event.getPos());
        if (notes.isEmpty() || !gate.inside().allMatch(pos -> overworld.isEmptyBlock(pos)
                || overworld.getBlockState(pos).is(SiftBlocks.PORTAL.get()))) {
            return;
        }
        Link link = previous;
        if (link == null) {
            link = new Link(gate, SiftReturnPortal.place(sift, gate, SCALE), notes);
            data.add(link);
        } else {
            data.changeNotes(link, notes);
        }
        setOpen(overworld, gate, true);
        link.active = true;
        spawnSinger(sift, link);
        data.setDirty();
        data.notes.remove(gate.base());
        overworld.playSound(null, gate.base(), SiftSounds.get("the_sift_portal_open"), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    private static Gate findGate(ServerLevel level, BlockPos note) {
        var city = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(BuiltinStructures.ANCIENT_CITY);
        if (city == null) {
            return null;
        }
        var seen = new HashSet<StructureStart>();
        Gate closest = null;
        double nearest = NOTE_RANGE * NOTE_RANGE;
        int minX = (note.getX() - NOTE_RANGE) >> 4;
        int minZ = (note.getZ() - NOTE_RANGE) >> 4;
        int maxX = (note.getX() + NOTE_RANGE) >> 4;
        int maxZ = (note.getZ() + NOTE_RANGE) >> 4;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!level.hasChunk(x, z)) {
                    continue;
                }
                for (var start : level.structureManager().startsForStructure(new ChunkPos(x, z), candidate -> candidate == city)) {
                    if (!seen.add(start) || !(start.getPieces().getFirst() instanceof PoolElementStructurePiece center)) {
                        continue;
                    }
                    Rotation rotation = center.getRotation();
                    Gate gate = Gate.overworld(center.getPosition().offset(new BlockPos(13, 18, 20).rotate(rotation)),
                            rotation.rotate(Direction.WEST));
                    double distance = gate.distanceToFrameSqr(note);
                    if (distance <= nearest && gate.frameLoaded(level)) {
                        closest = gate;
                        nearest = distance;
                    }
                }
            }
        }
        return closest;
    }

    /**
     * Which of Mielon's eight Sift notes (1-8) a portal note block plays: the order of the
     * touch. The first row block played sounds note 1, the next different block played within
     * the 6 s window sounds note 2, and so on up to 8, whichever blocks they are. When the
     * window lapses the sequence starts again from note 1. 0 = not a portal note (vanilla audio).
     *
     * @param recent row blocks played in the current window, including the one just played
     */
    static int portalNoteSound(List<BlockPos> row, Map<BlockPos, Long> recent) {
        if (row.isEmpty()) {
            return 0;
        }
        long played = row.stream().filter(recent::containsKey).count();
        return (int) Mth.clamp(played, 1, NOTE_BLOCKS);
    }

    // A row must exist in full before its note blocks use the portal's timbre.
    // This preserves normal note-block sounds elsewhere in the Ancient City.
    static boolean portalNoteRow(ServerLevel level, BlockPos latest) {
        return !portalNoteRowOf(level, latest).isEmpty();
    }

    private static List<BlockPos> portalNoteRowOf(ServerLevel level, BlockPos latest) {
        for (Direction along : List.of(Direction.EAST, Direction.SOUTH)) {
            for (int offset = 0; offset < NOTE_BLOCKS; offset++) {
                BlockPos first = latest.relative(along, -offset);
                List<BlockPos> row = IntStream.range(0, NOTE_BLOCKS)
                        .mapToObj(i -> first.relative(along, i)).toList();
                if (notesPresent(level, row)) {
                    return row;
                }
            }
        }
        return List.of();
    }

    private static List<BlockPos> melody(ServerLevel level, Map<BlockPos, Long> played, BlockPos latest) {
        if (played.size() < NOTE_BLOCKS) {
            return List.of();
        }
        for (Direction along : List.of(Direction.EAST, Direction.SOUTH)) {
            for (int offset = 0; offset < NOTE_BLOCKS; offset++) {
                BlockPos first = latest.relative(along, -offset);
                List<BlockPos> row = IntStream.range(0, NOTE_BLOCKS)
                        .mapToObj(i -> first.relative(along, i)).toList();
                if (row.stream().allMatch(played::containsKey) && notesPresent(level, row)) {
                    return row;
                }
            }
        }
        return List.of();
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

    static void setOpen(ServerLevel level, Gate gate, boolean open) {
        var portal = SiftBlocks.PORTAL.get();
        var state = open ? portal.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, gate.across().getAxis())
                .setValue(SiftPortalBlock.SURFACE, SiftPortalBlock.Surface.FIELD)
                : Blocks.AIR.defaultBlockState();
        gate.inside().filter(pos -> open || level.getBlockState(pos).is(portal))
                .forEach(pos -> level.setBlock(pos, open && pos.equals(gate.base())
                        ? state.setValue(SiftPortalBlock.SURFACE, SiftPortalBlock.Surface.CENTER) : state, Block.UPDATE_ALL));
        if (open && level.getBlockEntity(gate.base()) instanceof SiftPortalSurface panel) {
            panel.configure(gate);
        }
    }

    private static void updateLegacySurface(ServerLevel level, Gate gate) {
        if (level == null || !level.hasChunkAt(gate.base())) {
            return;
        }
        var state = level.getBlockState(gate.base());
        var portal = SiftBlocks.PORTAL.get();
        if (state.is(portal) && state.getValue(SiftPortalBlock.SURFACE) == SiftPortalBlock.Surface.LEGACY
                && gate.frameLoaded(level) && gate.inside().allMatch(pos -> level.getBlockState(pos).is(portal))) {
            setOpen(level, gate, true);
        }
    }

    private static void checkPortals(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        long now = overworld.getGameTime();
        if (now % CHECK_INTERVAL != 0) {
            return;
        }
        Links data = links(overworld);
        data.notes.values().removeIf(times -> times.values().stream().allMatch(tick -> now - tick > NOTE_WINDOW));
        ServerLevel sift = event.getServer().getLevel(SIFT);
        for (Link link : data.byOrigin.values()) {
            Gate origin = link.origin;
            if (link.active && origin.frameLoaded(overworld) && link.notes.stream().allMatch(overworld::hasChunkAt)
                    && (!notesPresent(overworld, link.notes) || !frameIntact(overworld, origin))) {
                close(overworld, data, link);
            }
            if (link.active) {
                updateLegacySurface(overworld, origin);
            }
            updateLegacySurface(sift, link.returnGate);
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
        if (!returning && (!notesPresent(source, link.notes) || !frameIntact(source, link.origin))) {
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

    record Gate(BlockPos base, Direction front, int left, int right, int height) {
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

        List<BlockPos> oldNotes() {
            return IntStream.range(-3, -3 + NOTE_BLOCKS).mapToObj(i -> at(i, -1).relative(front, 2)).toList();
        }

        boolean frameLoaded(ServerLevel level) {
            for (int offset = left - 1; offset <= right + 1; offset += 8) {
                if (!level.hasChunkAt(at(offset, 0))) {
                    return false;
                }
            }
            return level.hasChunkAt(at(right + 1, 0));
        }

        double distanceToFrameSqr(BlockPos pos) {
            Direction across = across();
            int offset = (pos.getX() - base.getX()) * across.getStepX()
                    + (pos.getZ() - base.getZ()) * across.getStepZ();
            int row = Mth.clamp(pos.getY() - base.getY(), -1, height);
            return at(Mth.clamp(offset, left - 1, right + 1), row).distSqr(pos);
        }
    }

    private static final class Link {
        private final Gate origin;
        private final Gate returnGate;
        private List<BlockPos> notes;
        private boolean active;
        private boolean singerSpawned;

        private Link(Gate origin, Gate returnGate, List<BlockPos> notes) {
            this.origin = origin;
            this.returnGate = returnGate;
            this.notes = notes;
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
            link.notes.forEach(pos -> cityNotes.put(pos, link));
            link.returnGate.inside().forEach(pos -> siftBlocks.put(pos, link));
        }

        private void changeNotes(Link link, List<BlockPos> notes) {
            link.notes.forEach(pos -> cityNotes.remove(pos, link));
            link.notes = notes;
            notes.forEach(pos -> cityNotes.put(pos, link));
        }

        private static Links load(CompoundTag tag, HolderLookup.Provider registries) {
            Links data = new Links();
            ListTag entries = tag.getList("links", Tag.TAG_COMPOUND);
            for (int i = 0; i < entries.size(); i++) {
                CompoundTag entry = entries.getCompound(i);
                Direction front = Direction.from2DDataValue(entry.getByte("front"));
                Gate origin = Gate.overworld(BlockPos.of(entry.getLong("origin")), front);
                boolean wide = entry.getBoolean("wideReturn");
                Gate returnGate = new Gate(BlockPos.of(entry.getLong("return")), front,
                        wide ? -5 : -2, wide ? 5 : 2, wide ? 7 : 5);
                long[] row = entry.getLongArray("notes");
                List<BlockPos> notes = row.length == NOTE_BLOCKS
                        ? java.util.Arrays.stream(row).mapToObj(BlockPos::of).toList() : origin.oldNotes();
                Link link = new Link(origin, returnGate, notes);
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
                entry.putBoolean("wideReturn", link.returnGate.height() == 7);
                entry.putLongArray("notes", link.notes.stream().mapToLong(BlockPos::asLong).toArray());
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
