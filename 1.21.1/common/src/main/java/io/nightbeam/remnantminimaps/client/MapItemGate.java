package io.nightbeam.remnantminimaps.client;

import io.nightbeam.remnantminimaps.RemnantMinimaps;
import io.nightbeam.remnantminimaps.client.compat.AccessorySlots;
import io.nightbeam.remnantminimaps.network.WorldInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Hides the maps while the player does not carry the item the server asks for. Off unless the server
 * (or the single-player world's server settings) turns it on. Only what is shown changes: the land
 * around the player is still charted, so the map is up to date once the item is there.
 */
public final class MapItemGate {
    private static final int CHECK_TICKS = 5;

    private static WorldInfo parsedFor;
    private static Predicate<ItemStack> filter = stack -> false;
    private static boolean carrying;
    private static int ticks;

    private MapItemGate() {}

    public static boolean minimapAllowed() {
        WorldInfo info = WorldInfoClient.info();
        return info == null || !info.minimapNeedsItem() || carrying;
    }

    public static boolean worldMapAllowed() {
        WorldInfo info = WorldInfoClient.info();
        return info == null || !info.worldMapNeedsItem() || carrying;
    }

    static void tick(LocalPlayer player) {
        WorldInfo info = WorldInfoClient.info();
        if (info == null || !info.minimapNeedsItem() && !info.worldMapNeedsItem()) {
            return;
        }
        if (info != parsedFor) {
            parsedFor = info;
            filter = parse(info.mapItems());
            ticks = 0;
        }
        if (ticks++ % CHECK_TICKS == 0) {
            carrying = carries(player);
        }
    }

    private static boolean carries(LocalPlayer player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && filter.test(stack)) {
                return true;
            }
        }
        return AccessorySlots.wears(player, filter);
    }

    private static Predicate<ItemStack> parse(List<String> entries) {
        List<ResourceLocation> items = new ArrayList<>();
        List<TagKey<Item>> tags = new ArrayList<>();
        for (String entry : entries) {
            boolean tag = entry.startsWith("#");
            ResourceLocation id = ResourceLocation.tryParse(tag ? entry.substring(1) : entry);
            if (id == null) {
                RemnantMinimaps.LOG.warn("The server's map item list has an invalid entry: {}", entry);
            } else if (tag) {
                tags.add(TagKey.create(Registries.ITEM, id));
            } else {
                items.add(id);
            }
        }
        return stack -> {
            if (items.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
                return true;
            }
            for (TagKey<Item> tag : tags) {
                if (stack.is(tag)) {
                    return true;
                }
            }
            return false;
        };
    }
}
