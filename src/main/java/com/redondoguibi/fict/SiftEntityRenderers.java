package com.redondoguibi.fict;

import java.util.function.Function;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

final class SiftEntityRenderers {
    private SiftEntityRenderers() {}

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        for (SiftSpecies species : SiftSpecies.values()) {
            if (Mcd2ExactMeshRenderer.hasOriginalMesh(species)) {
                event.registerEntityRenderer(SiftEntities.type(species),
                        context -> new Mcd2ExactMeshRenderer(context, species));
                continue;
            }
            event.registerEntityRenderer(SiftEntities.type(species), context -> {
                var model = new Model<SiftMob>(mob -> species.id, texture(species));
                return switch (species) {
                    case STALKER, SPROUT -> new CombatMobRenderer(context, model);
                    case BLOOMBUD -> new GeoEntityRenderer<>(context, model) {
                        @Override
                        protected void applyRotations(SiftMob mob, PoseStack pose, float age, float bodyYaw,
                                                      float partial, float scale) {
                            // The exported Bloombud's face points toward local +Z.
                            super.applyRotations(mob, pose, age, bodyYaw + 180, partial, scale);
                        }

                        @Override
                        protected float getDeathMaxRotation(SiftMob mob) {
                            return 0;
                        }
                    };
                    default -> new GeoEntityRenderer<>(context, model);
                };
            });
        }
        event.registerEntityRenderer(SiftEntities.SPIT.get(), SiftProjectileRenderer::new);
        event.registerEntityRenderer(SiftEntities.SICKLE_ARC.get(), SiftSickleClient.ArcRenderer::new);
        event.registerEntityRenderer(SiftEntities.MONARCH_SHARD.get(), Mcd2ExactMeshRenderer.ShardRenderer::new);
    }

    private static final class CombatMobRenderer extends GeoEntityRenderer<SiftMob> {
        private CombatMobRenderer(EntityRendererProvider.Context context, GeoModel<SiftMob> model) {
            super(context, model);
        }

        @Override
        public void renderRecursively(PoseStack pose, SiftMob mob, GeoBone bone, RenderType type,
                                      MultiBufferSource buffers, VertexConsumer vertices, boolean rerender, float partial,
                                      int light, int overlay, int color) {
            var attachment = switch (bone.getName()) {
                case "LeftClaw" -> SiftVfxRenderer.Attachment.LEFT_CLAW;
                case "RightClaw" -> SiftVfxRenderer.Attachment.RIGHT_CLAW;
                case "tendril_4" -> SiftVfxRenderer.Attachment.TENDRIL;
                default -> null;
            };
            boolean track = attachment != null && !rerender && SiftVfxRenderer.usesAttachment(mob.getId(), attachment);
            if (attachment != null) {
                bone.setTrackingMatrices(track);
            }
            super.renderRecursively(pose, mob, bone, type, buffers, vertices, rerender, partial, light, overlay, color);
            if (track) {
                float tipY = attachment == SiftVfxRenderer.Attachment.TENDRIL ? -8F / 16 : -5F / 16;
                var tip = bone.getLocalSpaceMatrix().transformPosition(0, tipY, 0, new Vector3f());
                SiftVfxRenderer.captureAttachment(mob.getId(), attachment, mob.getPosition(partial).add(tip.x, tip.y, tip.z));
            }
        }
    }

    private static String texture(SiftSpecies species) {
        return switch (species) {
            case BLUB_MEADOWS, BLUB_CARAPACE -> "blub/" + species.id;
            default -> species.id + "/" + species.id;
        };
    }

    private static final class Model<T extends GeoAnimatable> extends GeoModel<T> {
        private final Function<T, String> id;
        private final ResourceLocation texture;

        private Model(Function<T, String> id, String texture) {
            this.id = id;
            this.texture = TheFict.id("textures/entity/" + texture + ".png");
        }

        @Override
        public ResourceLocation getModelResource(T entity) {
            return TheFict.id("geo/" + id.apply(entity) + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(T entity) {
            return texture;
        }

        @Override
        public ResourceLocation getAnimationResource(T entity) {
            return TheFict.id("animations/" + id.apply(entity) + ".animation.json");
        }
    }
}
