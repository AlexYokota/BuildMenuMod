package BuildMenu.modclass.util;

import java.util.ArrayList;
import java.util.List;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.entity.mobs.PlayerMob;
import necesse.inventory.InventoryRange;
import necesse.level.maps.Level;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.SettlementInventory;

public class BuildMenuInventoryUtil {

    public static List<InventoryRange> buildAvailabilityRanges(Level level, PlayerMob player, int tileX, int tileY) {
        List<InventoryRange> ranges = new ArrayList<>();
        ranges.add(new InventoryRange(player.getInv().main));
        ranges.add(new InventoryRange(player.getInv().cloud));

        if (level.isServer()) {
            SettlementsWorldData settlementsData = SettlementsWorldData.getSettlementsData(level.getServer());
            ServerSettlementData serverData = settlementsData.getServerDataAtTile(level.getIdentifier(), tileX, tileY);
            if (serverData != null) {
                for (SettlementInventory inv : serverData.storageManager.getStorage()) {
                    InventoryRange range = inv.getInventoryRange();
                    if (range != null) {
                        ranges.add(range);
                    }
                }
            }
        }
        return ranges;
    }
}