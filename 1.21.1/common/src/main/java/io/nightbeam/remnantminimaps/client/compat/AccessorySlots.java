package io.nightbeam.remnantminimaps.client.compat;

import io.nightbeam.remnantminimaps.RemnantMinimaps;
import io.nightbeam.remnantminimaps.platform.Services;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Looks into the accessory slots of Curios, Trinkets and Accessories, whichever is installed. Through
 * reflection, so none of them is needed to build or run the mod; if one changes its API, its slots are
 * skipped and the log says so.
 */
public final class AccessorySlots {
    private record Api(String modId, Method inventoryOf, Method isEquipped) {}

    private static List<Api> apis;

    private AccessorySlots() {}

    public static boolean wears(LivingEntity entity, Predicate<ItemStack> filter) {
        if (apis == null) {
            apis = find();
        }
        for (Api api : List.copyOf(apis)) {
            try {
                Object inventory = unwrap(api.inventoryOf().invoke(null, entity));
                if (inventory != null && Boolean.TRUE.equals(api.isEquipped().invoke(inventory, filter))) {
                    return true;
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                RemnantMinimaps.LOG.warn("Could not read the slots of {}; map items in them are not seen", api.modId(), e);
                apis.remove(api);
            }
        }
        return false;
    }

    private static List<Api> find() {
        List<Api> found = new ArrayList<>();
        add(found, "curios", "top.theillusivec4.curios.api.CuriosApi", "getCuriosInventory",
                "top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
        add(found, "trinkets", "dev.emi.trinkets.api.TrinketsApi", "getTrinketComponent",
                "dev.emi.trinkets.api.TrinketComponent");
        add(found, "accessories", "io.wispforest.accessories.api.AccessoriesCapability", "get",
                "io.wispforest.accessories.api.AccessoriesCapability");
        return found;
    }

    private static void add(List<Api> found, String modId, String holder, String getter, String inventory) {
        if (!Services.PLATFORM.isModLoaded(modId)) {
            return;
        }
        try {
            Method inventoryOf = Class.forName(holder).getMethod(getter, LivingEntity.class);
            Method isEquipped = Class.forName(inventory).getMethod("isEquipped", Predicate.class);
            found.add(new Api(modId, inventoryOf, isEquipped));
        } catch (ReflectiveOperationException | LinkageError e) {
            RemnantMinimaps.LOG.warn("This version of {} is not supported; map items in its slots are not seen", modId, e);
        }
    }

    /** The APIs answer with an Optional, Forge's LazyOptional, or the inventory itself. */
    private static Object unwrap(Object value) throws ReflectiveOperationException {
        if (value != null && value.getClass().getName().endsWith(".LazyOptional")) {
            value = value.getClass().getMethod("resolve").invoke(value);
        }
        return value instanceof Optional<?> optional ? optional.orElse(null) : value;
    }
}
