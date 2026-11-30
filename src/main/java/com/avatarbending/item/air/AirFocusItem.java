package com.avatarbending.item.air;

import com.avatarbending.core.air.StaffFocus;
import net.minecraft.world.item.ItemStack;

/** An item that focuses airbending (staffs, metal fans). */
public interface AirFocusItem {
    StaffFocus.Kind focusKind(ItemStack stack);
}
