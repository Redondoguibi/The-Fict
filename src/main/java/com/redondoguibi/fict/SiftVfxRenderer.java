package com.redondoguibi.fict;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

final class SiftVfxRenderer {
    private static final int MAX_EFFECTS = 96;
    private static final RenderType TYPE = RenderType.create("thefict_combat", DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS, 16384, false, false, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(TheFict.id("textures/vfx/combat.png"), false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setOutputState(RenderStateShard.PARTICLES_TARGET)
                    .createCompositeState(false));
    private static final List<ActiveEffect> EFFECTS = new ArrayList<>();
    private static ClientLevel currentLevel;

    private SiftVfxRenderer() {}

    static void register() {
        SiftVisual.receiveOnClient(SiftVfxRenderer::accept);
        NeoForge.EVENT_BUS.addListener(SiftVfxRenderer::tick);
        NeoForge.EVENT_BUS.addListener(SiftVfxRenderer::render);
    }

    static void accept(SiftVisual visual) {
        var level = checkLevel();
        if (level == null) {
            return;
        }
        if (visual.kind() == SiftVisual.Kind.SPROUT_BREAK) {
            EFFECTS.removeIf(effect -> effect.visual.kind() == SiftVisual.Kind.SPROUT_BEAM
                    && effect.visual.actor() == visual.actor());
        }
        if (visual.kind() == SiftVisual.Kind.NESTER_DASH || visual.kind() == SiftVisual.Kind.STALKER_DASH) {
            EFFECTS.removeIf(effect -> effect.visual.actor() == visual.actor()
                    && (effect.visual.kind() == SiftVisual.Kind.NESTER_CHARGE || effect.visual.kind() == SiftVisual.Kind.STALKER_CHARGE));
        }
        SiftAttackEmitters.onCue(level, visual);
        switch (visual.kind()) {
            case NESTER_HIT, SWIPE, TONGUE, SPROUT_BREAK, ENRAGE, FUSEFLY -> {
                return;
            }
            default -> {}
        }
        if (EFFECTS.size() >= MAX_EFFECTS) {
            EFFECTS.removeFirst();
        }
        EFFECTS.add(new ActiveEffect(level, visual));
    }

    enum Attachment {
        LEFT_CLAW, RIGHT_CLAW, TENDRIL;

        boolean usedBy(SiftVisual.Kind kind) {
            return switch (kind) {
                case STALKER_CHARGE, STALKER_DASH, STALKER_HIT -> this != TENDRIL;
                case SPROUT_CHARGE, SPROUT_BEAM -> this == TENDRIL;
                default -> false;
            };
        }
    }

    static void captureAttachment(int actor, Attachment attachment, Vec3 position) {
        for (ActiveEffect effect : EFFECTS) {
            if (effect.visual.actor() == actor && attachment.usedBy(effect.visual.kind())) {
                effect.attachments[attachment.ordinal()] = new BoneSample(position, effect.age);
            }
        }
    }

    static boolean usesAttachment(int actor, Attachment attachment) {
        for (ActiveEffect effect : EFFECTS) {
            if (effect.visual.actor() == actor && attachment.usedBy(effect.visual.kind())) {
                return true;
            }
        }
        return false;
    }

    private static ClientLevel checkLevel() {
        ClientLevel level = Minecraft.getInstance().level;
        if (currentLevel != level) {
            currentLevel = level;
            EFFECTS.clear();
        }
        return level;
    }

    private static void tick(ClientTickEvent.Post event) {
        var level = checkLevel();
        if (level == null || Minecraft.getInstance().isPaused()) {
            return;
        }
        for (ActiveEffect effect : EFFECTS) {
            effect.tick(level);
        }
        EFFECTS.removeIf(ActiveEffect::expired);
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || checkLevel() == null || EFFECTS.isEmpty()) {
            return;
        }
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Vec3 camera = event.getCamera().getPosition();
        var mesh = new SiftVfxMesh(buffers.getBuffer(TYPE), event.getCamera());
        float partial = Minecraft.getInstance().isPaused() ? 0 : event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (ActiveEffect effect : EFFECTS) {
            if (effect.position.distanceToSqr(camera) < 72 * 72) {
                SiftVfxScenes.render(mesh, effect, currentLevel, partial);
            }
        }
        buffers.endBatch(TYPE);
    }

    static final class ActiveEffect {
        final SiftVisual visual;
        final BlockHitResult stain;
        int age;
        private int missingTicks;
        private Vec3 position;
        private final BoneSample[] attachments = new BoneSample[Attachment.values().length];

        ActiveEffect(ClientLevel level, SiftVisual visual) {
            this.visual = visual;
            this.position = visual.origin();
            stain = visual.kind() == SiftVisual.Kind.GLOB_BURST ? SiftAttackEmitters.stainFloor(level, visual.origin()) : null;
        }

        void tick(ClientLevel level) {
            age++;
            Entity actor = level.getEntity(visual.actor());
            Vec3 previous = position;
            if (visual.kind().followsTrail()) {
                missingTicks = actor == null ? missingTicks + 1 : 0;
                if (actor != null) {
                    position = attach(actor, 1);
                }
            } else if (visual.kind() == SiftVisual.Kind.SPROUT_BEAM) {
                missingTicks = actor == null || level.getEntity(visual.target()) == null ? missingTicks + 1 : 0;
            }
            SiftAttackEmitters.tick(level, this, actor, position.subtract(previous));
        }

        boolean expired() {
            return age >= visual.kind().lifetime || missingTicks >= 7;
        }

        float elapsed(float partial) {
            return age + partial;
        }

        Vec3 origin(ClientLevel level, float partial) {
            Entity actor = level.getEntity(visual.actor());
            if (actor == null) {
                return position;
            }
            BoneSample sample = attachment(actor, Attachment.TENDRIL);
            return sample != null ? sample.point : actor.getPosition(partial).add(0, actor.getBbHeight() * 0.18, 0);
        }

        Vec3 target(ClientLevel level, float partial) {
            Entity target = level.getEntity(visual.target());
            return target == null ? visual.end() : target.getPosition(partial).add(0, target.getBbHeight() * 0.62, 0);
        }

        private static Vec3 attach(Entity entity, float partial) {
            return entity.getPosition(partial).add(0, entity.getBbHeight() * 0.58, 0);
        }

        private BoneSample attachment(Entity actor, Attachment attachment) {
            BoneSample sample = attachments[attachment.ordinal()];
            return sample != null && age - sample.age <= 2 && sample.point.distanceToSqr(actor.position()) < 16
                    ? sample : null;
        }

        Vec3 claw(Entity actor, boolean left, float partial) {
            BoneSample sample = attachment(actor, left ? Attachment.LEFT_CLAW : Attachment.RIGHT_CLAW);
            if (sample != null) {
                return sample.point;
            }
            Vec3 forward = Vec3.directionFromRotation(0, actor.getYRot());
            Vec3 side = SiftVfxMesh.UP.cross(forward).scale(left ? 0.55 : -0.55);
            return attach(actor, partial).add(forward.scale(0.5)).add(side);
        }

    }

    private record BoneSample(Vec3 point, int age) {}
}
