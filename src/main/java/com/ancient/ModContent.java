package com.ancient;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.*;
import net.minecraft.item.*;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public class ModContent {
    public static final ToolMaterial FLINT = new ToolMaterial() {
        public int getDurability() { return 80; }
        public float getMiningSpeedMultiplier() { return 3.0f; }
        public float getAttackDamage() { return 0.5f; }
        public int getMiningLevel() { return 0; }
        public int getEnchantability() { return 10; }
        public Ingredient getRepairIngredient() { return Ingredient.ofItems(Items.FLINT); }
    };
    public static final Block TOTEM_HEAD = new TotemHeadBlock(FabricBlockSettings.copyOf(Blocks.CARVED_PUMPKIN));
    public static EntityType<AncientGolemEntity> GOLEM;

    private static Item item(String name, Item item, net.minecraft.registry.RegistryKey<ItemGroup> group) {
        Registry.register(Registries.ITEM, AncientMod.id(name), item);
        ItemGroupEvents.modifyEntriesEvent(group).register(e -> e.add(item));
        return item;
    }

    public static void register() {
        item("flint_sword", new SwordItem(FLINT, 3, -2.4f, new Item.Settings()), ItemGroups.COMBAT);
        item("flint_pickaxe", new PickaxeItem(FLINT, 1, -2.8f, new Item.Settings()) {}, ItemGroups.TOOLS);
        item("flint_axe", new AxeItem(FLINT, 6.0f, -3.2f, new Item.Settings()) {}, ItemGroups.TOOLS);
        item("flint_shovel", new ShovelItem(FLINT, 1.5f, -3.0f, new Item.Settings()), ItemGroups.TOOLS);
        item("flint_hoe", new HoeItem(FLINT, 0, -3.0f, new Item.Settings()) {}, ItemGroups.TOOLS);
        item("diamond_ingot", new Item(new Item.Settings()), ItemGroups.INGREDIENTS);
        Registry.register(Registries.BLOCK, AncientMod.id("totem_head"), TOTEM_HEAD);
        item("totem_head", new BlockItem(TOTEM_HEAD, new Item.Settings()), ItemGroups.FUNCTIONAL);

        GOLEM = Registry.register(Registries.ENTITY_TYPE, AncientMod.id("ancient_golem"),
                FabricEntityTypeBuilder.<AncientGolemEntity>create(SpawnGroup.MISC, AncientGolemEntity::new)
                        .dimensions(EntityDimensions.fixed(1.4f, 2.7f)).build());
        FabricDefaultAttributeRegistry.register(GOLEM, AncientGolemEntity.attributes());
    }
}
