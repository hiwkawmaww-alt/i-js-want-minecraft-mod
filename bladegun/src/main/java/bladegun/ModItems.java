package bladegun;

import bladegun.item.LegendaryMaterial;
import bladegun.item.KusanagiItem;
import bladegun.item.PlanetBreakerItem;
import bladegun.item.PlasmaRepeaterItem;
import bladegun.item.WarBellItem;
import net.minecraft.component.DataComponentTypes;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

public class ModItems {
    private static Item.Settings legendary() {
        return new Item.Settings().rarity(Rarity.EPIC).fireproof()
                .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    public static final Item KUSANAGI = register("kusanagi",
            new KusanagiItem(LegendaryMaterial.KUSANAGI, 3, -2.0f, legendary()));

    public static final Item PLANET_BREAKER = register("planet_breaker",
            new PlanetBreakerItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof()
                    .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)));

    public static final Item PLASMA_REPEATER = register("plasma_repeater",
            new PlasmaRepeaterItem(new Item.Settings().maxDamage(1500).rarity(Rarity.RARE)));

    public static final Item WAR_BELL = register("war_bell",
            new WarBellItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC)));

    public static final Item ROBOT_SPAWN_EGG = register("robot_spawn_egg",
            new SpawnEggItem(ModEntities.ROBOT, 0x6b7280, 0xff2222, new Item.Settings()));

    public static final Item SHOGUN_SPAWN_EGG = register("shogun_spawn_egg",
            new SpawnEggItem(ModEntities.SHOGUN, 0x7f1d1d, 0xfacc15, new Item.Settings()));

    public static final ItemGroup GROUP = Registry.register(Registries.ITEM_GROUP,
            Identifier.of(BladeGun.MOD_ID, "main"),
            FabricItemGroup.builder()
                    .icon(() -> new ItemStack(KUSANAGI))
                    .displayName(Text.translatable("itemGroup.bladegun.main"))
                    .entries((ctx, entries) -> {
                        entries.add(KUSANAGI);
                        entries.add(PLASMA_REPEATER);
                        entries.add(WAR_BELL);
                        entries.add(ModBlocks.SEALED_ALTAR);
                        entries.add(PLANET_BREAKER);
                        entries.add(ROBOT_SPAWN_EGG);
                        entries.add(SHOGUN_SPAWN_EGG);
                    }).build());

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(BladeGun.MOD_ID, name), item);
    }

    public static void init() {}
}
