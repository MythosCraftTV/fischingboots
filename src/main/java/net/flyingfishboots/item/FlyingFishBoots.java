package net.flyingfishboots.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

public final class FlyingFishBoots {
    private static final String TAG = "flying_fish_boots";

    private FlyingFishBoots() {
    }

    public static boolean matches(ItemStack stack) {
        if (!stack.is(Items.LEATHER_BOOTS)) {
            return false;
        }
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return data.copyTag().getByteOr(TAG, (byte) 0) == 1;
    }
}
