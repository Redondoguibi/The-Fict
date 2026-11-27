package com.redondoguibi.fict;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.zip.InflaterInputStream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Draws the original MCD2 skinned triangle meshes, rather than substituting
 * GeckoLib cubes. Assets are baked from the authorized glTF source files by
 * scripts/bake_mcd2_nine.py. The animation samples come from the original
 * glTF bone translation, quaternion rotation and scale tracks.
 *
 * This renderer does not change AI, damage, worldgen or registration.
 */
final class Mcd2ExactMeshRenderer extends EntityRenderer<SiftMob> {
    private static final Logger LOGGER = LoggerFactory.getLogger(Mcd2ExactMeshRenderer.class);
    // Keyed by mesh name: one species can have several looks (the Blub's biome variants).
    private static final Map<String, Model> MODELS = new HashMap<>();
    private static final Map<String, Model> STATIC_MODELS = new HashMap<>();

    static void renderStatic(String name, ResourceLocation texture, PoseStack pose,
                             MultiBufferSource buffers, int light) {
        Model model = STATIC_MODELS.computeIfAbsent(name, Mcd2ExactMeshRenderer::readModel);
        if (model.idle != null) {
            draw(model, model.idle, 0, pose.last(),
                    buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, 0xFFFFFFFF);
        }
    }

    private static final ResourceLocation MONARCH_EYES = TheFict.id("textures/entity/monarch/eyes.png");
    private final Map<SiftMob, Playback> playback = new WeakHashMap<>();
    private final Map<String, ResourceLocation> textures = new HashMap<>();
    private final SiftSpecies species;

    Mcd2ExactMeshRenderer(EntityRendererProvider.Context context, SiftSpecies species) {
        super(context);
        this.species = species;
    }

    @Override
    public ResourceLocation getTextureLocation(SiftMob entity) {
        return textures.computeIfAbsent(entity.meshName(),
                name -> TheFict.id("textures/entity/" + name + "/" + name + ".png"));
    }

    @Override
    public void render(SiftMob mob, float entityYaw, float partialTicks, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        Model model = MODELS.computeIfAbsent(mob.meshName(), Mcd2ExactMeshRenderer::readModel);
        if (model == null || model.indices.length == 0) {
            return;
        }
        double age = mob.level().getGameTime() + (double) partialTicks;
        // The sync field keeps only the low 32 bits of the server tick.
        float actionAge = (int) mob.level().getGameTime() - mob.mcd2ActionStartTick() + partialTicks;
        var move = mob instanceof SiftMonarch ? SiftMonarchGoal.Move.fromKind(mob.mcd2ActionKind()) : null;
        Playback state = playback.computeIfAbsent(mob, ignored -> new Playback());
        Clip clip = chooseClip(model, mob, state, age, move, actionAge);
        if (clip == null) {
            return;
        }

        // Server-authoritative action start tick prevents latency from shifting
        // muzzle/projectile cues. Idle/walk loops restart on each state change.
        float time;
        boolean monarchAction = move != null && clip == model.roles.get(move.role);
        if (monarchAction) {
            time = Math.max(0, actionAge) / move.ticks * clip.duration;
        } else if (clip == model.action || clip == model.support) {
            time = Math.max(0, actionAge) / 20.0F;
        } else if (clip == model.hurt) {
            time = (float) Math.max(0, age - state.hurtStartAge) / 20.0F;
        } else if (clip == model.death) {
            time = Math.max(0, mob.deathTime + partialTicks) / 20.0F;
        } else {
            time = (float) Math.max(0, age - state.clipStartAge) / 20.0F;
        }
        // The original 14s Sprout lifelink track is retimed to the 100-tick
        // support ability; otherwise it visibly continues after the beam stops.
        if (clip == model.support) {
            time *= clip.duration / (SiftCombatTiming.supportDurationTicks() / 20.0F);
        }
        boolean oneShot = monarchAction || clip == model.action || clip == model.support
                || clip == model.hurt || clip == model.death;
        float progress = clip.frames.length < 2 || clip.duration <= 0
                ? 0 : oneShot ? Mth.clamp(time / clip.duration, 0, 1)
                : (time % clip.duration) / clip.duration;
        pose.pushPose();
        float rotation = monarchAction ? Mth.rotLerp(partialTicks, mob.yRotO, mob.getYRot())
                : Mth.rotLerp(partialTicks, mob.yBodyRotO, mob.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(-rotation));
        // getScale() is the SCALE attribute (config mobs.<id>.size); the hitbox follows it too.
        float nativeScale = species.nativeRenderScale() * mob.getScale();
        pose.scale(nativeScale, nativeScale, nativeScale);
        boolean echo = mob instanceof SiftMonarch monarch && monarch.isEcho();
        ResourceLocation texture = getTextureLocation(mob);
        RenderType material = echo ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
        float curl = mob instanceof SiftSprout sprout ? sprout.curlAmount(partialTicks) : 0;
        boolean glint = mob instanceof SiftSprout sprout && sprout.hasEnchantmentGlint();
        VertexConsumer surface = glint ? ItemRenderer.getFoilBuffer(buffers, material, false, true)
                : buffers.getBuffer(material);
        draw(model, clip, progress, pose.last(), surface, packedLight,
                echo ? 0x9A8DDDFF : 0xFFFFFFFF, curl);
        if (species == SiftSpecies.MONARCH) {
            draw(model, clip, progress, pose.last(), buffers.getBuffer(RenderType.eyes(MONARCH_EYES)),
                    LightTexture.FULL_BRIGHT, echo ? 0x8877BAFF : 0xFFFFFFFF);
        }
        pose.popPose();
        super.render(mob, entityYaw, partialTicks, pose, buffers, packedLight);
    }

    private static void draw(Model model, Clip clip, float progress, PoseStack.Pose normalPose,
                             VertexConsumer output, int packedLight, int color) {
        draw(model, clip, progress, normalPose, output, packedLight, color, 0);
    }

    /** The Sprout's head starts at this height (model units); everything below is tentacle. */
    private static final float SPROUT_HEAD_BASE = 2.5F;

    /**
     * Pulls the Sprout's tentacles up under its head and in towards its axis, by curl
     * (0 = out, 1 = fully curled). The head itself is left as it is.
     */
    private static void curlTentacle(float[] v, int at, float curl) {
        float y = v[at + 1];
        if (y < SPROUT_HEAD_BASE) {
            float inward = 1 - 0.6F * curl;
            v[at] *= inward;
            v[at + 1] = y + (SPROUT_HEAD_BASE - y) * curl;
            v[at + 2] *= inward;
        }
    }

    private static void draw(Model model, Clip clip, float progress, PoseStack.Pose normalPose,
                             VertexConsumer output, int packedLight, int color, float curl) {
        float[] tri = curl > 0 ? new float[9] : null;
        float f = progress * (clip.frames.length - 1);
        int first = Mth.clamp((int) f, 0, clip.frames.length - 1);
        int second = Math.min(first + 1, clip.frames.length - 1);
        float alpha = f - first;
        float[] a = clip.frames[first];
        float[] b = clip.frames[second];

        Matrix4f matrix = normalPose.pose();

        for (int i = 0; i < model.indices.length; i += 3) {
            int ia = model.indices[i], ib = model.indices[i + 1], ic = model.indices[i + 2];
            int aa = ia * 3, bb = ib * 3, cc = ic * 3;
            float x1 = Mth.lerp(alpha, a[aa], b[aa]), y1 = Mth.lerp(alpha, a[aa + 1], b[aa + 1]),
                    z1 = Mth.lerp(alpha, a[aa + 2], b[aa + 2]);
            float x2 = Mth.lerp(alpha, a[bb], b[bb]), y2 = Mth.lerp(alpha, a[bb + 1], b[bb + 1]),
                    z2 = Mth.lerp(alpha, a[bb + 2], b[bb + 2]);
            float x3 = Mth.lerp(alpha, a[cc], b[cc]), y3 = Mth.lerp(alpha, a[cc + 1], b[cc + 1]),
                    z3 = Mth.lerp(alpha, a[cc + 2], b[cc + 2]);
            if (tri != null) {
                tri[0] = x1; tri[1] = y1; tri[2] = z1;
                tri[3] = x2; tri[4] = y2; tri[5] = z2;
                tri[6] = x3; tri[7] = y3; tri[8] = z3;
                curlTentacle(tri, 0, curl);
                curlTentacle(tri, 3, curl);
                curlTentacle(tri, 6, curl);
                x1 = tri[0]; y1 = tri[1]; z1 = tri[2];
                x2 = tri[3]; y2 = tri[4]; z2 = tri[5];
                x3 = tri[6]; y3 = tri[7]; z3 = tri[8];
            }
            float ux = x2 - x1, uy = y2 - y1, uz = z2 - z1;
            float vx = x3 - x1, vy = y3 - y1, vz = z3 - z1;
            float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
            float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 0.000001F) {
                continue;
            }
            nx /= len; ny /= len; nz /= len;
            emit(output, matrix, normalPose, x1, y1, z1, model.uv[ia * 2], model.uv[ia * 2 + 1],
                    nx, ny, nz, packedLight, color);
            emit(output, matrix, normalPose, x2, y2, z2, model.uv[ib * 2], model.uv[ib * 2 + 1],
                    nx, ny, nz, packedLight, color);
            emit(output, matrix, normalPose, x3, y3, z3, model.uv[ic * 2], model.uv[ic * 2 + 1],
                    nx, ny, nz, packedLight, color);
            // The vanilla entity render buffer is QUADS: degenerate fourth
            // vertex preserves the triangle without changing its silhouette.
            emit(output, matrix, normalPose, x3, y3, z3, model.uv[ic * 2], model.uv[ic * 2 + 1],
                    nx, ny, nz, packedLight, color);
        }
    }

    private static void emit(VertexConsumer out, Matrix4f pose, PoseStack.Pose normal,
                             float x, float y, float z, float u, float v,
                             float nx, float ny, float nz, int light, int color) {
        out.addVertex(pose, x, y, z)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(normal, nx, ny, nz);
    }

    private static Clip chooseClip(Model model, SiftMob mob, Playback state, double age,
                                   SiftMonarchGoal.Move move, float actionAge) {
        if (mob.hurtTime > 0 && state.lastHurtTime <= 0) {
            state.hurtStartAge = age;
        }
        state.lastHurtTime = mob.hurtTime;
        if (mob.isDeadOrDying() && model.death != null) {
            return state.changeTo(model.death, age);
        }

        int actionKind = mob.mcd2ActionKind();
        Clip activeAction = move != null ? model.roles.get(move.role)
                : actionKind == 1 ? model.support : actionKind == 0 ? model.action : null;
        // Sequence zero is the default before any action occurred. A cancelled
        // support spell is kind 2 and must not accidentally play a basic attack.
        if (mob.mcd2ActionSequence() != 0 && activeAction != null) {
            float actionDuration = move != null ? move.ticks : activeAction == model.support
                    ? SiftCombatTiming.supportDurationTicks()
                    : activeAction.duration * 20.0F;
            if (actionAge >= 0 && actionAge < actionDuration) {
                return state.changeTo(activeAction, age);
            }
        }
        if (model.hurt != null && !Double.isNaN(state.hurtStartAge)
                && age - state.hurtStartAge < model.hurt.duration * 20.0F) {
            return state.changeTo(model.hurt, age);
        }
        boolean moving = mob.getDeltaMovement().horizontalDistanceSqr() > 0.0004
                || mob.species().flies() && mob.getDeltaMovement().lengthSqr() > 0.0004;
        if (moving) {
            state.lastMovingAge = age;
        }
        // Brief nav/AI pauses must not restart the walking clip every frame.
        boolean visuallyMoving = moving || age - state.lastMovingAge < 3.0F;
        return state.changeTo(visuallyMoving && model.walk != null ? model.walk : model.idle, age);
    }

    private static Model readModel(String name) {
        String base = "mcd2_mesh/" + name;
        try {
            JsonObject manifest;
            try (InputStream stream = open(base + ".json");
                 InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                manifest = JsonParser.parseReader(reader).getAsJsonObject();
            }
            int vertices;
            int[] indices;
            float[] uv;
            try (DataInputStream in = new DataInputStream(open(base + ".fmesh"))) {
                byte[] magic = new byte[4];
                in.readFully(magic);
                if (!Arrays.equals(magic, new byte[]{'F', 'M', 'B', '1'})) {
                    throw new IOException("Invalid MCD2 mesh signature: " + name);
                }
                vertices = in.readInt();
                int indexCount = in.readInt();
                if (vertices < 1 || vertices > 100000 || indexCount < 3 || indexCount > 1000000
                        || indexCount % 3 != 0) {
                    throw new IOException("Invalid mesh dimensions: " + name);
                }
                uv = new float[vertices * 2];
                for (int i = 0; i < uv.length; i++) uv[i] = in.readFloat();
                indices = new int[indexCount];
                for (int i = 0; i < indices.length; i++) {
                    indices[i] = in.readInt();
                    if (indices[i] < 0 || indices[i] >= vertices) {
                        throw new IOException("Invalid vertex index in " + name);
                    }
                }
            }
            JsonObject roles = manifest.getAsJsonObject("roles");
            Map<String, Clip> clips = new HashMap<>();
            Map<String, Clip> byRole = new HashMap<>();
            for (String key : roles.keySet()) {
                String clipName = roles.get(key).getAsString();
                Clip clip = clips.get(clipName);
                if (clip == null) {
                    clip = readClip(base + "__" + clipName + ".fanim", vertices);
                    clips.put(clipName, clip);
                }
                byRole.put(key, clip);
            }
            Model model = new Model(indices, uv, byRole.get("idle"), byRole.get("walk"),
                    byRole.get("action"), byRole.get("support"), byRole.get("hurt"), byRole.get("death"), byRole);
            LOGGER.info("Loaded authentic MCD2 mesh for {}: {} triangles and {} animation roles",
                    name, indices.length / 3, roles.size());
            return model;
        } catch (Exception error) {
            LOGGER.error("Could not load authentic MCD2 mesh for {}", name, error);
            return new Model(new int[0], new float[0], null, null, null, null, null, null, Map.of());
        }
    }

    private static Clip readClip(String path, int vertices) throws IOException {
        try (DataInputStream in = new DataInputStream(open(path))) {
            return decodeClip(in, vertices, path);
        }
    }

    // BEGIN decodeClip
    /**
     * FAN1: float32 xyz per vertex per frame, deflated (what the bake scripts write).
     * FAN2: release format from scripts/optimize_release_jar.py. Per axis a float origin and
     * step, then deflated uint16 positions: frame-to-frame deltas (mod 2^16), ordered
     * axis, vertex, frame, with all high bytes before all low bytes. Error is below 1/65535
     * of the clip's extent, far under one texel.
     */
    static Clip decodeClip(DataInputStream in, int vertices, String path) throws IOException {
        byte[] magic = new byte[4];
        in.readFully(magic);
        boolean quantized = magic[0] == 'F' && magic[1] == 'A' && magic[2] == 'N' && magic[3] == '2';
        if (!quantized && !(magic[0] == 'F' && magic[1] == 'A' && magic[2] == 'N' && magic[3] == '1')) {
            throw new IOException("Invalid MCD2 animation signature: " + path);
        }
        int count = in.readInt();
        int frames = in.readInt();
        float duration = in.readFloat();
        if (count != vertices || frames < 2 || frames > 1000 || duration < 0 || duration > 180) {
            throw new IOException("Invalid MCD2 clip dimensions: " + path);
        }
        int values = count * 3;
        float[][] data = new float[frames][values];
        if (!quantized) {
            java.nio.FloatBuffer floats = java.nio.ByteBuffer.wrap(inflateExactly(in, values * frames * 4, path))
                    .asFloatBuffer(); // big-endian, as DataOutputStream wrote it
            for (float[] frame : data) floats.get(frame);
            return new Clip(data, duration);
        }
        float[] origin = new float[3];
        float[] step = new float[3];
        for (int axis = 0; axis < 3; axis++) origin[axis] = in.readFloat();
        for (int axis = 0; axis < 3; axis++) step[axis] = in.readFloat();
        int total = values * frames;
        byte[] bytes = inflateExactly(in, total * 2, path);
        int k = 0;
        for (int axis = 0; axis < 3; axis++) {
            for (int vertex = 0; vertex < count; vertex++) {
                int index = vertex * 3 + axis;
                int position = 0;
                for (int frame = 0; frame < frames; frame++, k++) {
                    position = (position + (((bytes[k] & 0xFF) << 8) | (bytes[total + k] & 0xFF))) & 0xFFFF;
                    data[frame][index] = origin[axis] + position * step[axis];
                }
            }
        }
        return new Clip(data, duration);
    }

    private static byte[] inflateExactly(InputStream in, int length, String path) throws IOException {
        byte[] out = new byte[length];
        try (InflaterInputStream inflated = new InflaterInputStream(in, new java.util.zip.Inflater(), 65536)) {
            int read = 0;
            while (read < length) {
                int n = inflated.read(out, read, length - read);
                if (n < 0) throw new IOException("Truncated MCD2 animation: " + path);
                read += n;
            }
        }
        return out;
    }
    // END decodeClip

    private static InputStream open(String path) throws IOException {
        ResourceLocation id = TheFict.id(path);
        var resource = Minecraft.getInstance().getResourceManager().getResource(id)
                .orElseThrow(() -> new IOException("Missing MCD2 resource: " + id));
        return resource.open();
    }

    private record Clip(float[][] frames, float duration) {}
    private record Model(int[] indices, float[] uv, Clip idle, Clip walk, Clip action,
                         Clip support, Clip hurt, Clip death, Map<String, Clip> roles) {}

    static final class ShardRenderer extends EntityRenderer<SiftMonarchShard> {
        private static final ResourceLocation SHARD = TheFict.id("textures/entity/monarch/shard.png");
        private static final ResourceLocation SENTINEL_SHARD = TheFict.id("textures/entity/sentinel/shard.png");
        private Model model;

        ShardRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(SiftMonarchShard entity) {
            return entity.sentinel() ? SENTINEL_SHARD : SHARD;
        }

        @Override
        public void render(SiftMonarchShard shard, float yaw, float partialTicks, PoseStack pose,
                           MultiBufferSource buffers, int light) {
            if (model == null) {
                model = readModel("monarch_shard");
            }
            if (model.idle == null) {
                return;
            }
            float age = shard.tickCount + partialTicks;
            pose.pushPose();
            pose.translate(0, 0.16 + Mth.sin(age * 0.24F) * 0.05, 0);
            if (shard.fired()) {
                var velocity = shard.getDeltaMovement();
                float turn = (float) Math.atan2(velocity.x, velocity.z);
                float pitch = (float) Math.atan2(velocity.y, velocity.horizontalDistance());
                pose.mulPose(Axis.YP.rotation(turn));
                pose.mulPose(Axis.XP.rotation(-pitch));
                pose.mulPose(Axis.ZP.rotationDegrees(age * 16));
            } else {
                pose.mulPose(Axis.YP.rotationDegrees(age * 5 + shard.getId() * 47));
                pose.mulPose(Axis.XP.rotationDegrees(68 + Mth.sin(age * 0.12F) * 8));
            }
            draw(model, model.idle, 0, pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(shard))),
                    LightTexture.FULL_BRIGHT, 0xFFFFFFFF);
            pose.popPose();
            super.render(shard, yaw, partialTicks, pose, buffers, light);
        }
    }

    private static final class Playback {
        private Clip currentClip;
        private double clipStartAge;
        private double hurtStartAge = Double.NaN;
        private int lastHurtTime;
        private double lastMovingAge = Double.NEGATIVE_INFINITY;

        private Clip changeTo(Clip selected, double age) {
            if (currentClip != selected) {
                currentClip = selected;
                clipStartAge = age;
            }
            return selected;
        }
    }
}
