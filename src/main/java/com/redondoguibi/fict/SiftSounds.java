package com.redondoguibi.fict;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class SiftSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, TheFict.MODID);

    private SiftSounds() {}

    static void register(IEventBus bus) {
        var resource = Objects.requireNonNull(SiftSounds.class.getResourceAsStream("/assets/thefict/sounds.json"));
        try (var reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
            for (String id : JsonParser.parseReader(reader).getAsJsonObject().keySet()) {
                SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(TheFict.id(id)));
            }
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
        SOUNDS.register(bus);
    }

    static SoundEvent get(String path) {
        return BuiltInRegistries.SOUND_EVENT.get(TheFict.id(path));
    }
}
