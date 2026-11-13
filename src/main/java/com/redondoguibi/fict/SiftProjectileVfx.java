package com.redondoguibi.fict;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import static com.redondoguibi.fict.SiftVfxMesh.Sprite.*;

final class SiftProjectileVfx {
    private SiftProjectileVfx() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(SiftProjectileVfx::afterEntityTick);
    }

    private static void afterEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof SiftSpit spit) || !(spit.level() instanceof ClientLevel level)) {
            return;
        }
        Vec3 point = spit.position();
        Vec3 previous = new Vec3(spit.xo, spit.yo, spit.zo);
        Vec3 velocity = point.subtract(previous);
        int age = spit.tickCount;
        if (spit.landed()) {
            if (age % 6 == 0) {
                emit(level, SiftParticles.ICHOR_DROP.get(), point.add(0.18, 0.11, -0.05), new Vec3(0.018, -0.035, 0));
            }
            return;
        }
        if (velocity.lengthSqr() < 0.001 || velocity.lengthSqr() > 9) {
            return;
        }
        switch (spit.shot()) {
            case ICHOR_POD -> {
                if ((age & 1) == 0) {
                    emit(level, SiftParticles.ICHOR_DROP.get(), point.lerp(previous, 0.32).add(0, -0.16, 0),
                            velocity.scale(0.18).add(0, -0.085, 0));
                }
            }
            case SCULK_DART -> {
                if (age == 1) {
                    Vec3 side = SiftVfxMesh.Basis.facing(velocity.normalize()).u().scale(0.09);
                    emit(level, SiftParticles.DART_SPLINTER.get(), previous, side);
                    emit(level, SiftParticles.DART_SPLINTER.get(), previous, side.scale(-1));
                }
            }
            case SENTINEL_ROTOR -> {
                if ((age & 1) == 0) {
                    var plane = SiftVfxMesh.Basis.facing(velocity.normalize());
                    float turn = age * Mth.TWO_PI / 11;
                    Vec3 edge = plane.v().scale(Mth.cos(turn) * 0.37).add(plane.u().scale(Mth.sin(turn) * 0.37));
                    Vec3 drift = velocity.scale(0.11);
                    emit(level, SiftParticles.ROTOR_CHIP.get(), point.add(edge), edge.scale(0.16).add(drift));
                    emit(level, SiftParticles.ROTOR_CHIP.get(), point.subtract(edge), edge.scale(-0.16).add(drift));
                }
            }
            case BLUE_GLOB -> {
                if (age % 3 == 1) {
                    emit(level, SiftParticles.BLUE_BUBBLE.get(), point.lerp(previous, 0.43).add(0, 0.10, 0),
                            velocity.scale(0.14).add(0, 0.045, 0));
                    emit(level, SiftParticles.BLUE_BEAD.get(), previous.add(0, -0.10, 0),
                            velocity.scale(0.12).add(0, -0.05, 0));
                }
            }
            case THORN_BURR -> {
                if (age % 7 == 4) {
                    Vec3 side = SiftVfxMesh.Basis.facing(velocity.normalize()).u().scale((age & 1) == 0 ? 0.22 : -0.22);
                    emit(level, SiftParticles.BURR_HUSK.get(), point.add(side), side.scale(0.26).add(0, -0.07, 0));
                }
            }
        }
    }

    static void impact(ClientLevel level, SiftVisual visual) {
        Vec3 normal = normal(visual);
        var plane = SiftVfxMesh.Basis.facing(normal);
        Vec3 point = visual.origin().add(normal.scale(0.065));
        switch (SiftShot.byId(visual.tint())) {
            case ICHOR_POD -> {
                for (int i = -2; i <= 2; i++) {
                    emit(level, SiftParticles.ICHOR_DROP.get(), point, normal.scale(0.13).add(plane.u().scale(i * 0.085)));
                }
            }
            case SCULK_DART -> {
                Vec3 travel = visual.end().subtract(visual.origin()).normalize();
                Vec3 rebound = travel.subtract(normal.scale(2 * travel.dot(normal))).scale(0.32);
                emit(level, SiftParticles.DART_SPLINTER.get(), point, rebound.add(plane.u().scale(0.13)));
                emit(level, SiftParticles.DART_SPLINTER.get(), point, rebound.subtract(plane.u().scale(0.17)));
                emit(level, SiftParticles.DART_SPLINTER.get(), point, rebound.add(plane.v().scale(0.14)));
            }
            case SENTINEL_ROTOR -> {
                for (Vec3 arm : new Vec3[]{plane.u(), plane.v(), plane.u().scale(-1), plane.v().scale(-1)}) {
                    Vec3 tangent = arm.cross(normal).scale(0.13);
                    emit(level, SiftParticles.ROTOR_CHIP.get(), point.add(arm.scale(0.20)),
                            arm.scale(0.16).add(tangent).add(normal.scale(0.065)));
                    emit(level, SiftParticles.ROTOR_CHIP.get(), point.add(arm.scale(0.27)),
                            arm.scale(0.09).add(tangent.scale(0.58)));
                }
            }
            case BLUE_GLOB -> {
                for (int i = 0; i < 11; i++) {
                    float angle = i * 2.39996F;
                    Vec3 lateral = plane.u().scale(Mth.cos(angle)).add(plane.v().scale(Mth.sin(angle)));
                    double speed = 0.12 + level.random.nextDouble() * 0.18;
                    emit(level, SiftParticles.BLUE_BEAD.get(), point.add(lateral.scale(0.09)),
                            normal.scale(0.095 + level.random.nextDouble() * 0.14).add(lateral.scale(speed)));
                }
                for (int i = -1; i <= 1; i++) {
                    emit(level, SiftParticles.BLUE_BUBBLE.get(), point.add(plane.u().scale(i * 0.14)),
                            normal.scale(0.06).add(0, 0.08, 0));
                }
            }
            case THORN_BURR -> {
                for (int i = 0; i < 5; i++) {
                    float angle = i * Mth.TWO_PI / 5;
                    Vec3 petal = plane.u().scale(Mth.cos(angle)).add(plane.v().scale(Mth.sin(angle)));
                    emit(level, SiftParticles.BURR_HUSK.get(), point, petal.scale(0.23).add(normal.scale(0.15)));
                }
            }
        }
    }

    static void renderImpact(SiftVfxMesh mesh, SiftVisual visual, float age) {
        Vec3 normal = normal(visual);
        var plane = SiftVfxMesh.Basis.facing(normal);
        Vec3 center = visual.origin().add(normal.scale(0.026));
        int white = SiftVfxMesh.UNTINTED;
        switch (SiftShot.byId(visual.tint())) {
            case ICHOR_POD -> {}
            case SCULK_DART -> {
                if (age < 7) {
                    mesh.stamp(DART_NICK, (int)(age / 2), center, plane, 0.63, 0.43, white, (7 - age) / 7);
                }
            }
            case SENTINEL_ROTOR -> {
                if (age < 11) {
                    double size = 0.54 + age * 0.073;
                    mesh.stamp(ROTOR_BREAK, (int)(age / 2.8F), center.add(normal.scale(age * 0.018)), plane,
                            size, size, white, Math.min(1, (11 - age) / 4));
                }
            }
            case BLUE_GLOB -> {
                if (visual.target() >= 0) {
                    double size = Math.min(0.84, 0.43 + age * 0.11);
                    mesh.stamp(BLUE_FOAM, Math.min(3, (int)(age / 3)), center, plane, size, size,
                            white, Math.min(1, (22 - age) / 7));
                }
            }
            case THORN_BURR -> {
                if (visual.target() >= 0) {
                    double height = Math.min(0.67, 0.23 + age * 0.073);
                    Vec3 root = center.add(normal.scale(height * 0.41));
                    float alpha = Math.min(1, (23 - age) / 8);
                    int frame = Math.min(3, (int)(age / 3));
                    mesh.stamp(BURR_SHOOT, frame, root, new SiftVfxMesh.Basis(plane.u(), normal), 0.72, height, white, alpha);
                    mesh.stamp(BURR_SHOOT, frame, root, new SiftVfxMesh.Basis(plane.v(), normal), 0.51, height * 0.78, white, alpha * 0.8F);
                }
            }
        }
    }

    private static Vec3 normal(SiftVisual visual) {
        if (visual.target() >= 0) {
            return Vec3.atLowerCornerOf(Direction.from3DDataValue(visual.target()).getNormal());
        }
        Vec3 back = visual.origin().subtract(visual.end()).normalize();
        return back.lengthSqr() < 0.01 ? SiftVfxMesh.UP : back;
    }

    private static void emit(ClientLevel level, ParticleOptions particle, Vec3 pos, Vec3 velocity) {
        level.addParticle(particle, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
    }
}
