package BuildMenu.modclass.util;

import BuildMenu.modclass.item.BuildMenuBlueprintItem;
import necesse.entity.mobs.PlayerMob;
import necesse.inventory.Inventory;
import necesse.inventory.InventoryItem;

public class BuildMenuBlueprintItemUtil {

    public static void consumeMatchingItem(PlayerMob player, String script) {
        if (BuildMenuBlueprintItemUtil.consumeMatchingItem(player.getInv().main, script)) {
            return;
        }
        BuildMenuBlueprintItemUtil.consumeMatchingItem(player.getInv().cloud, script);
    }

    private static boolean consumeMatchingItem(Inventory inventory, String script) {
        for (int i = 0; i < inventory.getSize(); ++i) {
            if (inventory.isSlotClear(i)) {
                continue;
            }
            InventoryItem stack = inventory.getItem(i);
            if (stack == null || stack.item == null) {
                continue;
            }
            if (!"buildmenublueprintitem".equals(stack.item.getStringID())) {
                continue;
            }
            String stackScript = stack.getGndData().getString(BuildMenuBlueprintItem.GND_SCRIPT_KEY, null);
            if (script.equals(stackScript)) {
                inventory.setItem(i, null);
                return true;
            }
        }
        return false;
    }
}