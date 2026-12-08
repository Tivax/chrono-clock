package com.chronoclock;

import net.fabricmc.api.ModInitializer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

public class ChronoClockMod implements ModInitializer {
    public static final String MOD_ID = "chrono_clock";

    public static final ResourceKey<Item> ITEM_KEY =
            ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "chrono_clock"));

    public static Item CHRONO_CLOCK;

    @Override
    public void onInitialize() {
        Item.Properties props = new Item.Properties()
                .setId(ITEM_KEY)
                .stacksTo(1)
                .rarity(Rarity.EPIC)
                .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
                .component(DataComponents.LORE, new ItemLore(List.of(
                        Component.literal("Right-click: Time Dilation (90s cooldown)").withStyle(ChatFormatting.AQUA),
                        Component.literal("Everyone but you slows to a crawl in a dark").withStyle(ChatFormatting.GRAY),
                        Component.literal("15-block zone for 10 seconds.").withStyle(ChatFormatting.GRAY),
                        Component.literal("Passive: Second Chance (10 min cooldown)").withStyle(ChatFormatting.GOLD),
                        Component.literal("Die with this in your inventory and you return").withStyle(ChatFormatting.GRAY),
                        Component.literal("at full health with Resistance for 60 seconds.").withStyle(ChatFormatting.GRAY)
                )));

        CHRONO_CLOCK = Registry.register(BuiltInRegistries.ITEM, ITEM_KEY, new ChronoClockItem(props));
        SecondChance.register();
        TimeDilation.register();
    }
}
