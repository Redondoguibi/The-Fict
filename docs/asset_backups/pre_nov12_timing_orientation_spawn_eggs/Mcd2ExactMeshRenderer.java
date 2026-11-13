package com.redondoguibi.fict;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.EnumMap;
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
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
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
    private static final Map<SiftSpecies, Model> MODELS = new EnumMap<>(SiftSpecies.class);
    private final Map<SiftMob, Playback> playback = new WeakHashMap<>();
    private final ResourceLocation texture;
    private final SiftSpecies species;

    Mcd2ExactMeshRenderer(EntityRendererProvider.Context context, SiftSpecies species) {
        super(context);
        this.species = species;
        texture = TheFict.id("textures/entity/" + species.id + "/" + species.id + ".png");
    }

    static boolean hasOriginalMesh(SiftSpecies species) {
        return switch (species) {
            case LOOTKIN, PRICKLE, TUNER, WOBBLE, SENTINEL, SPROUT, FUSEFLY, HURLER, ROAMROOT -> true;
            default -> false;
        };
    }

    @Override
    public ResourceLocation getTextureLocation(SiftMob entity) {
        return texture;
    }

    @Override
    public void render(SiftMob mob, float entityYaw, float partialTicks, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        Model model = MODELS.computeIfAbsent(species, Mcd2ExactMeshRenderer::readModel);
        if (model == null || model.indices.length == 0) {
            return;
        }
        float age = mob.tickCount + partialTicks;
        Playback state = playback.computeIfAbsent(mob, ignored -> new Playback(mob.mcd2ActionSequence()));
        Clip clip = chooseClip(model, mob, state, age);
        if (clip == null) {
            return;
        }

        float time = age / 20.0F;
        if (clip == model.action || clip == model.support) {
            time = Math.max(0, (age - state.actionStart) / 20.0F);
        } else if (clip == model.hurt) {
            time = Math.max(0, (10 - mob.hurtTime + partialTicks) / 20.0F);
        } else if (clip == model.death) {
            time = Math.max(0, (age - state.deathStart) / 20.0F);
        }
        float progress = clip.frames.length < 2 || clip.duration <= 0
                ? 0 : (clip == model.action || clip == model.support || clip == model.hurt || clip == model.death
                ? Mth.clamp(time / clip.duration, 0, 1)
                : (time % clip.duration) / clip.duration);
        float f = progress * (clip.frames.length - 1);
        int first = Mth.clamp((int) f, 0, clip.frames.length - 1);
        int second = Math.min(first + 1, clip.frames.length - 1);
        float alpha = f - first;
        float[] a = clip.frames[first];
        float[] b = clip.frames[second];

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTicks, mob.yBodyRotO, mob.yBodyRot)));
        Matrix4f matrix = pose.last().pose();
        PoseStack.Pose normalPose = pose.last();
        VertexConsumer output = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));

        for (int i = 0; i < model.indices.length; i += 3) {
            int ia = model.indices[i], ib = model.indices[i + 1], ic = model.indices[i + 2];
            int aa = ia * 3, bb = ib * 3, cc = ic * 3;
            float x1 = Mth.lerp(alpha, a[aa], b[aa]), y1 = Mth.lerp(alpha, a[aa + 1], b[aa + 1]),
                    z1 = Mth.lerp(alpha, a[aa + 2], b[aa + 2]);
            float x2 = Mth.lerp(alpha, a[bb], b[bb]), y2 = Mth.lerp(alpha, a[bb + 1], b[bb + 1]),
                    z2 = Mth.lerp(alpha, a[bb + 2], b[bb + 2]);
            float x3 = Mth.lerp(alpha, a[cc], b[cc]), y3 = Mth.lerp(alpha, a[cc + 1], b[cc + 1]),
                    z3 = Mth.lerp(alpha, a[cc + 2], b[cc + 2]);
            float ux = x2 - x1, uy = y2 - y1, uz = z2 - z1;
            float vx = x3 - x1, vy = y3 - y1, vz = z3 - z1;
            float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
            float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 0.000001F) {
                continue;
            }
            nx /= len; ny /= len; nz /= len;
            emit(output, matrix, normalPose, x1, y1, z1, model.uv[ia * 2], model.uv[ia * 2 + 1],
                    nx, ny, nz, packedLight);
            emit(output, matrix, normalPose, x2, y2, z2, model.uv[ib * 2], model.uv[ib * 2 + 1],
                    nx, ny, nz, packedLight);
            emit(output, matrix, normalPose, x3, y3, z3, model.uv[ic * 2], model.uv[ic * 2 + 1],
                    nx, ny, nz, packedLight);
            // The vanilla entity render buffer is QUADS: degenerate fourth
            // vertex preserves the triangle without changing its silhouette.
            emit(output, matrix, normalPose, x3, y3, z3, model.uv[ic * 2], model.uv[ic * 2 + 1],
                    nx, ny, nz, packedLight);
        }
        pose.popPose();
        super.render(mob, entityYaw, partialTicks, pose, buffers, packedLight);
    }

    private static void emit(VertexConsumer out, Matrix4f pose, PoseStack.Pose normal,
                             float x, float y, float z, float u, float v,
                             float nx, float ny, float nz, int light) {
        out.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(normal, nx, ny, nz);
    }

    private static Clip chooseClip(Model model, SiftMob mob, Playback state, float age) {
        if (mob.isDeadOrDying() && model.death != null) {
            if (Float.isNaN(state.deathStart)) {
                state.deathStart = age;
            }
            return model.death;
        }
        int action = mob.mcd2ActionSequence();
        if (action != state.lastAction) {
            state.lastAction = action;
            state.actionStart = age;
        }
        Clip activeAction = mob.mcd2ActionKind() == 1 && model.support != null ? model.support : model.action;
        if (activeAction != null && age - state.actionStart <= activeAction.duration * 20.0F) {
            return activeAction;
        }
        if (mob.hurtTime > 0 && model.hurt != null) {
            return model.hurt;
        }
        return mob.getDeltaMovement().horizontalDistanceSqr() > 0.0001D && model.walk != null
                ? model.walk : model.idle;
    }

    private static Model readModel(SiftSpecies species) {
        String base = "mcd2_mesh/" + species.id;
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
                    throw new IOException("Invalid MCD2 mesh signature: " + species.id);
                }
                vertices = in.readInt();
                int indexCount = in.readInt();
                if (vertices < 1 || vertices > 100000 || indexCount < 3 || indexCount > 1000000
                        || indexCount % 3 != 0) {
                    throw new IOException("Invalid mesh dimensions: " + species.id);
                }
                uv = new float[vertices * 2];
                for (int i = 0; i < uv.length; i++) uv[i] = in.readFloat();
                indices = new int[indexCount];
                for (int i = 0; i < indices.length; i++) {
                    indices[i] = in.readInt();
                    if (indices[i] < 0 || indices[i] >= vertices) {
                        throw new IOException("Invalid vertex index in " + species.id);
                    }
                }
            }
            JsonObject roles = manifest.getAsJsonObject("roles");
            Map<String, Clip> clips = new HashMap<>();
            for (String key : roles.keySet()) {
                String clipName = roles.get(key).getAsString();
                Clip clip = clips.get(clipName);
                if (clip == null) {
                    clip = readClip(base + "__" + clipName + ".fanim", vertices);
                    clips.put(clipName, clip);
                }
            }
            Model model = new Model(indices, uv,
                    clip(clips, roles, "idle"), clip(clips, roles, "walk"),
                    clip(clips, roles, "action"), clip(clips, roles, "support"), clip(clips, roles, "hurt"),
                    clip(clips, roles, "death"));
            LOGGER.info("Loaded authentic MCD2 mesh for {}: {} triangles and {} animation roles",
                    species.id, indices.length / 3, roles.size());
            return model;
        } catch (Exception error) {
            LOGGER.error("Could not load authentic MCD2 mesh for {}", species.id, error);
            return new Model(new int[0], new float[0], null, null, null, null, null, null);
        }
    }

    private static Clip clip(Map<String, Clip> clips, JsonObject roles, String role) {
        return roles.has(role) ? clips.get(roles.get(role).getAsString()) : null;
    }

    private static Clip readClip(String path, int vertices) throws IOException {
        try (DataInputStream in = new DataInputStream(open(path))) {
            byte[] magic = new byte[4];
            in.readFully(magic);
            if (!Arrays.equals(magic, new byte[]{'F', 'A', 'N', '1'})) {
                throw new IOException("Invalid MCD2 animation signature: " + path);
            }
            int count = in.readInt();
            int frames = in.readInt();
            float duration = in.readFloat();
            if (count != vertices || frames < 2 || frames > 1000 || duration < 0 || duration > 180) {
                throw new IOException("Invalid MCD2 clip dimensions: " + path);
            }
            float[][] data = new float[frames][count * 3];
            try (DataInputStream inflated = new DataInputStream(new InflaterInputStream(in))) {
                for (float[] frame : data) {
                    for (int i = 0; i < frame.length; i++) frame[i] = inflated.readFloat();
                }
            }
            return new Clip(data, duration);
        }
    }

    private static InputStream open(String path) throws IOException {
        ResourceLocation id = TheFict.id(path);
        var resource = Minecraft.getInstance().getResourceManager().getResource(id)
                .orElseThrow(() -> new IOException("Missing MCD2 resource: " + id));
        return resource.open();
    }

    private record Clip(float[][] frames, float duration) {}
    private record Model(int[] indices, float[] uv, Clip idle, Clip walk, Clip action,
                         Clip support, Clip hurt, Clip death) {}

    private static final class Playback {
        private int lastAction;
        private float actionStart = Float.NEGATIVE_INFINITY;
        private float deathStart = Float.NaN;

        private Playback(int sequence) {
            lastAction = sequence;
        }
    }
}
