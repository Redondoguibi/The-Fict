package com.redondoguibi.fict;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Renders the Monarch's original UI sprite without replacing any vanilla assets. */
final class SiftMonarchBossbar {
    private static final ResourceLocation TEXTURE =
            TheFict.id("textures/gui/monarch_bossbar_revisada_128x32.png");
    private static final int SPRITE_WIDTH = 128;
    private static final int HEIGHT = 32;
    // The bar is drawn wider than the sprite: the end caps and the central crown keep their
    // pixels, and a near-uniform slice of each straight run (columns 36-41 and their mirror,
    // 86-91) is repeated to lengthen it. The whole bar stays centred on the screen.
    private static final int EXTRA_PER_SIDE = 64;
    private static final int LEFT_SLICE = 36;
    private static final int RIGHT_SLICE = 86;
    private static final int SLICE = 6;
    private static final int LEFT_RUN_END = 42;   // first column of the crown
    private static final int CROWN_END = 86;      // first column after the crown
    private static final int WIDTH = SPRITE_WIDTH + 2 * EXTRA_PER_SIDE;
    // The exact health channel bounds within the original sprite, lengthened with it.
    private static final int FILL_X = 7;
    private static final int FILL_Y = 16;
    private static final int FILL_WIDTH = 114 + 2 * EXTRA_PER_SIDE;
    private static final int FILL_HEIGHT = 4;

    private SiftMonarchBossbar() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(SiftMonarchBossbar::render);
    }

    private static void render(CustomizeGuiOverlayEvent.BossEventProgress event) {
        var boss = event.getBossEvent();
        var name = boss.getName();
        if (!(name.getContents() instanceof TranslatableContents contents)
                || !SiftMonarch.BOSS_BAR_NAME_KEY.equals(contents.getKey())) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getResourceManager().getResource(TEXTURE).isEmpty()) {
            return; // Retain the vanilla bar if a resource is unexpectedly missing.
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int center = graphics.guiWidth() / 2;
        int x = center - WIDTH / 2;
        int y = event.getY() + 1;

        event.setCanceled(true);
        event.setIncrement(HEIGHT + minecraft.font.lineHeight + 5);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        piece(graphics, x, y, 0, LEFT_RUN_END);
        repeat(graphics, x + LEFT_RUN_END, y, LEFT_SLICE);
        piece(graphics, x + LEFT_RUN_END + EXTRA_PER_SIDE, y, LEFT_RUN_END, CROWN_END - LEFT_RUN_END);
        repeat(graphics, x + CROWN_END + EXTRA_PER_SIDE, y, RIGHT_SLICE);
        piece(graphics, x + CROWN_END + 2 * EXTRA_PER_SIDE, y, CROWN_END, SPRITE_WIDTH - CROWN_END);
        RenderSystem.disableBlend();

        int remaining = Mth.lerpDiscrete(Mth.clamp(boss.getProgress(), 0.0F, 1.0F), 0, FILL_WIDTH);
        if (remaining < FILL_WIDTH) {
            // Darken only the depleted portion; the decorative pixels stay unchanged.
            graphics.fill(x + FILL_X + remaining, y + FILL_Y,
                    x + FILL_X + FILL_WIDTH, y + FILL_Y + FILL_HEIGHT, 0xE812101B);
        }
        graphics.drawCenteredString(minecraft.font, name, center, event.getY() - 9, 0xFFFFFF);
    }

    /** Columns [u, u + width) of the sprite at (x, y), unscaled. */
    private static void piece(GuiGraphics graphics, int x, int y, int u, int width) {
        graphics.blit(TEXTURE, x, y, u, 0.0F, width, HEIGHT, SPRITE_WIDTH, HEIGHT);
    }

    /** Fills EXTRA_PER_SIDE columns with copies of a SLICE-wide strip starting at u. */
    private static void repeat(GuiGraphics graphics, int x, int y, int u) {
        for (int done = 0; done < EXTRA_PER_SIDE; done += SLICE) {
            piece(graphics, x + done, y, u, Math.min(SLICE, EXTRA_PER_SIDE - done));
        }
    }
}
