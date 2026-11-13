package com.redondoguibi.fict;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

final class SiftSickleItem extends SwordItem {
    private static final int DAMAGE = 7;
    private static final int CAST_COOLDOWN = 100;
    private static final AttributeModifier PAIRED_DAMAGE = new AttributeModifier(
            TheFict.id("paired_sickle_damage"), DAMAGE, AttributeModifier.Operation.ADD_VALUE);

    SiftSickleItem(Tier tier) {
        super(tier, new Item.Properties().fireResistant()
                .attributes(createAttributes(tier, DAMAGE - 1 - tier.getAttackDamageBonus(), -2F)));
    }

    static void registerCombat() {
        NeoForge.EVENT_BUS.addListener(SiftSickleItem::equipmentChanged);
        NeoForge.EVENT_BUS.addListener(SiftSickleItem::beforeAttack);
    }

    static boolean holdsPair(LivingEntity entity) {
        var sickle = SiftEquipment.SIFT_SICKLE.get();
        return entity.getMainHandItem().is(sickle) && entity.getOffhandItem().is(sickle);
    }

    private static void equipmentChanged(LivingEquipmentChangeEvent event) {
        if (event.getSlot().getType() == EquipmentSlot.Type.HAND && event.getEntity() instanceof Player player) {
            syncPairDamage(player);
        }
    }

    private static void beforeAttack(AttackEntityEvent event) {
        syncPairDamage(event.getEntity());
    }

    private static void syncPairDamage(Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        var damage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (holdsPair(player)) {
            if (!damage.hasModifier(PAIRED_DAMAGE.id())) {
                damage.addTransientModifier(PAIRED_DAMAGE);
            }
        } else {
            damage.removeModifier(PAIRED_DAMAGE.id());
        }
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && holdsPair(player)) {
            player.getOffhandItem().hurtAndBreak(1, player, EquipmentSlot.OFFHAND);
        }
        super.postHurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !holdsPair(player) || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel server) {
            syncPairDamage(player);
            float damage = 3 + (float)player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            var arc = new SiftSickleArc(server, player, damage);
            if (!server.addFreshEntity(arc)) {
                return InteractionResultHolder.fail(stack);
            }
            player.getCooldowns().addCooldown(this, CAST_COOLDOWN);
            server.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7F, 1.3F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
