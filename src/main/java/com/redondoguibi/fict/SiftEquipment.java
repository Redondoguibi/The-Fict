package com.redondoguibi.fict;

import java.util.List;
import java.util.stream.Stream;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.tags.TagKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

final class SiftEquipment {
    private static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, TheFict.MODID);
    private static final Tier TOOL_MATERIAL = new Tier() {
        @Override public int getUses() { return Tiers.NETHERITE.getUses(); }
        @Override public float getSpeed() { return Tiers.NETHERITE.getSpeed(); }
        @Override public float getAttackDamageBonus() { return Tiers.NETHERITE.getAttackDamageBonus(); }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return Tiers.NETHERITE.getIncorrectBlocksForDrops(); }
        @Override public int getEnchantmentValue() { return Tiers.NETHERITE.getEnchantmentValue(); }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(INGOT.get()); }
    };
    private static final DeferredItem<Item> INGOT =
            SiftBlocks.ITEMS.registerSimpleItem("sift_gold_ingot", new Item.Properties().fireResistant());
    static final DeferredItem<SiftSickleItem> SIFT_SICKLE =
            SiftBlocks.ITEMS.register("sift_sickle", () -> new SiftSickleItem(TOOL_MATERIAL));
    private static final net.neoforged.neoforge.registries.DeferredHolder<ArmorMaterial, ArmorMaterial> ARMOR =
            ARMOR_MATERIALS.register("sift_gold", () -> {
                ArmorMaterial netherite = ArmorMaterials.NETHERITE.value();
                return new ArmorMaterial(netherite.defense(), netherite.enchantmentValue(), netherite.equipSound(),
                        () -> Ingredient.of(INGOT.get()), List.of(new ArmorMaterial.Layer(TheFict.id("sift_gold"))),
                        netherite.toughness(), netherite.knockbackResistance());
            });

    private SiftEquipment() {}

    static void register(IEventBus bus) {
        ARMOR_MATERIALS.register(bus);
        SiftSickleItem.registerCombat();
        SiftBlocks.ITEMS.registerSimpleItem("sift_gold_scrap", new Item.Properties().fireResistant());
        SiftBlocks.ITEMS.registerSimpleItem("sift_gold_raw_nugget");
        SiftBlocks.ITEMS.register("sift_gold_upgrade_smithing_template", SiftEquipment::upgradeTemplate);
        SiftBlocks.ITEMS.register("sift_gold_sword", () -> new SwordItem(TOOL_MATERIAL,
                tool(SwordItem.createAttributes(TOOL_MATERIAL, 3.0F, -2.4F))));
        SiftBlocks.ITEMS.register("sift_gold_pickaxe", () -> new PickaxeItem(TOOL_MATERIAL,
                tool(PickaxeItem.createAttributes(TOOL_MATERIAL, 1.0F, -2.8F))));
        SiftBlocks.ITEMS.register("sift_gold_axe", () -> new AxeItem(TOOL_MATERIAL,
                tool(AxeItem.createAttributes(TOOL_MATERIAL, 5.0F, -3.0F))));
        SiftBlocks.ITEMS.register("sift_gold_shovel", () -> new ShovelItem(TOOL_MATERIAL,
                tool(ShovelItem.createAttributes(TOOL_MATERIAL, 1.5F, -3.0F))));
        SiftBlocks.ITEMS.register("sift_gold_hoe", () -> new HoeItem(TOOL_MATERIAL,
                tool(HoeItem.createAttributes(TOOL_MATERIAL, -4.0F, 0.0F))));
        armor(ArmorItem.Type.HELMET);
        armor(ArmorItem.Type.CHESTPLATE);
        armor(ArmorItem.Type.LEGGINGS);
        armor(ArmorItem.Type.BOOTS);
    }

    /** Dropped by the Monarch; works in the smithing table like the Netherite Upgrade template. */
    private static SmithingTemplateItem upgradeTemplate() {
        String key = "item." + TheFict.MODID + ".smithing_template.sift_gold_upgrade.";
        return new SmithingTemplateItem(
                Component.translatable(key + "applies_to").withStyle(ChatFormatting.BLUE),
                Component.translatable(key + "ingredients").withStyle(ChatFormatting.BLUE),
                Component.translatable("upgrade." + TheFict.MODID + ".sift_gold_upgrade").withStyle(ChatFormatting.GRAY),
                Component.translatable(key + "base_slot_description"),
                Component.translatable(key + "additions_slot_description"),
                // The vanilla ghost icons of the empty slots: armour and tools, then an ingot.
                emptySlots("armor_slot_helmet", "slot_sword", "armor_slot_chestplate", "slot_pickaxe",
                        "armor_slot_leggings", "slot_axe", "armor_slot_boots", "slot_hoe", "slot_shovel"),
                emptySlots("slot_ingot"));
    }

    private static List<ResourceLocation> emptySlots(String... names) {
        return Stream.of(names).map(name -> ResourceLocation.withDefaultNamespace("item/empty_" + name)).toList();
    }

    private static Item.Properties tool(net.minecraft.world.item.component.ItemAttributeModifiers attributes) {
        return new Item.Properties().fireResistant().attributes(attributes);
    }

    private static void armor(ArmorItem.Type type) {
        String id = "sift_gold_" + type.getName();
        SiftBlocks.ITEMS.register(id, () -> new ArmorItem(ARMOR, type,
                new Item.Properties().durability(type.getDurability(37)).fireResistant()) {
            @Override
            public net.minecraft.world.item.component.ItemAttributeModifiers getDefaultAttributeModifiers() {
                return super.getDefaultAttributeModifiers().withModifierAdded(Attributes.MAX_HEALTH,
                        new AttributeModifier(TheFict.id(id + "_health"), 1, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.bySlot(type.getSlot()));
            }
        });
    }
}
