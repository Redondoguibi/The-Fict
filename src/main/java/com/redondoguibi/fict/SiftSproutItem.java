package com.redondoguibi.fict;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A tamed Sprout with its tentacles curled up. It keeps the creature's whole save data
 * (owner, health, name); using it on any block sets the Sprout down there, unfurling.
 */
final class SiftSproutItem extends Item {
    /** Position, motion and identity are rebuilt where the Sprout is set down. */
    private static final String[] TRANSIENT = {"UUID", "Pos", "Motion", "Rotation", "FallDistance", "Fire",
            "OnGround", "PortalCooldown", "SiftPortalAnchor", "Sitting", "HurtTime", "HurtByTimestamp", "DeathTime"};

    SiftSproutItem() {
        super(new Item.Properties().stacksTo(1));
    }

    static ItemStack of(SiftSprout sprout) {
        CompoundTag data = new CompoundTag();
        sprout.saveWithoutId(data);
        for (String key : TRANSIENT) {
            data.remove(key);
        }
        ItemStack stack = new ItemStack(SiftEntities.CURLED_SPROUT.get());
        CustomData.set(DataComponents.CUSTOM_DATA, stack, data);
        if (sprout.hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, sprout.getCustomName());
        }
        return stack;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos clicked = context.getClickedPos();
        BlockPos pos = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty()
                ? clicked : clicked.relative(context.getClickedFace());
        if (!(SiftEntities.type(SiftSpecies.SPROUT).create(level) instanceof SiftSprout sprout)) {
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null && !data.isEmpty()) {
            sprout.load(data.copyTag());
        } else if (context.getPlayer() != null) {
            sprout.tame(context.getPlayer());   // a fresh one (creative tab) belongs to whoever plants it
        }
        float yaw = context.getPlayer() != null ? context.getPlayer().getYRot() + 180 : 0;
        sprout.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
        sprout.setYHeadRot(yaw);
        sprout.yBodyRot = yaw;
        if (!level.noCollision(sprout)) {
            return InteractionResult.FAIL;
        }
        sprout.startGrowing();
        level.addFreshEntity(sprout);
        level.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, pos);
        stack.consume(1, context.getPlayer());
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null && data.contains("Health")) {
            lines.add(Component.translatable("item.thefict.curled_sprout.health",
                    String.format("%.0f", data.copyTag().getFloat("Health"))).withStyle(ChatFormatting.GRAY));
        }
        var registries = context.registries();
        if (data != null && registries != null && data.contains("body_armor_item")) {
            var charm = net.minecraft.world.item.ItemStack.parseOptional(registries, data.copyTag().getCompound("body_armor_item"));
            charm.getOrDefault(DataComponents.ENCHANTMENTS, net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY)
                    .entrySet().forEach(entry -> lines.add(net.minecraft.world.item.enchantment.Enchantment
                            .getFullname(entry.getKey(), entry.getIntValue()).copy().withStyle(ChatFormatting.LIGHT_PURPLE)));
        }
        lines.add(Component.translatable("item.thefict.curled_sprout.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
