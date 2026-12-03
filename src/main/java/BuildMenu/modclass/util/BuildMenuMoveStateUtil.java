package BuildMenu.modclass.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.inventory.container.settlement.events.SettlementSingleStorageEvent;
import necesse.inventory.container.settlement.events.SettlementWorkstationEvent;
import necesse.inventory.itemFilter.ItemCategoriesFilter;
import necesse.level.maps.Level;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.SettlementInventory;
import necesse.level.maps.levelData.settlementData.SettlementWorkstation;
import necesse.level.maps.levelData.settlementData.SettlementWorkstationRecipe;

public class BuildMenuMoveStateUtil {

    public static class SettlementAssignmentSnapshot {
        public final int offsetX;
        public final int offsetY;
        public final boolean isWorkstation;
        public final ItemCategoriesFilter filter;
        public final int priority;
        public final ArrayList<SettlementWorkstationRecipe> recipes;

        private SettlementAssignmentSnapshot(int offsetX, int offsetY, boolean isWorkstation,
                ItemCategoriesFilter filter, int priority, ArrayList<SettlementWorkstationRecipe> recipes) {
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.isWorkstation = isWorkstation;
            this.filter = filter;
            this.priority = priority;
            this.recipes = recipes;
        }

        public static SettlementAssignmentSnapshot forStorage(int offsetX, int offsetY, SettlementInventory inventory) {
            return new SettlementAssignmentSnapshot(offsetX, offsetY, false, inventory.filter, inventory.priority, null);
        }

        public static SettlementAssignmentSnapshot forWorkstation(int offsetX, int offsetY, SettlementWorkstation workstation) {
            return new SettlementAssignmentSnapshot(offsetX, offsetY, true, null, 0, workstation.recipes);
        }
    }

    public static class PendingMoveGroup {
        public final int levelIdentifierHashCode;
        public final int originalTileX;
        public final int originalTileY;
        public final String originalScript;
        public final List<SettlementAssignmentSnapshot> settlementSnapshots;

        public PendingMoveGroup(int levelIdentifierHashCode, int originalTileX, int originalTileY, String originalScript, List<SettlementAssignmentSnapshot> settlementSnapshots) {
            this.levelIdentifierHashCode = levelIdentifierHashCode;
            this.originalTileX = originalTileX;
            this.originalTileY = originalTileY;
            this.originalScript = originalScript;
            this.settlementSnapshots = settlementSnapshots;
        }
    }

    private static final Map<ServerClient, PendingMoveGroup> pending = new HashMap<>();

    public static void setPending(ServerClient client, PendingMoveGroup group) {
        pending.put(client, group);
    }

    public static PendingMoveGroup getPending(ServerClient client) {
        return pending.get(client);
    }

    public static PendingMoveGroup cancelPending(ServerClient client) {
        return pending.remove(client);
    }

    public static List<SettlementAssignmentSnapshot> captureSettlementAssignments(Server server, Level level, int minX, int minY, int maxX, int maxY) {
        List<SettlementAssignmentSnapshot> snapshots = new ArrayList<>();
        for (int tx = minX; tx <= maxX; ++tx) {
            for (int ty = minY; ty <= maxY; ++ty) {
                ServerSettlementData settlementData = SettlementsWorldData.getSettlementsData(server)
                        .getServerDataAtTile(level.getIdentifier(), tx, ty);
                if (settlementData == null) {
                    continue;
                }
                SettlementInventory inventory = settlementData.storageManager.getStorage(tx, ty);
                if (inventory != null) {
                    snapshots.add(SettlementAssignmentSnapshot.forStorage(tx - minX, ty - minY, inventory));
                }
                SettlementWorkstation workstation = settlementData.storageManager.getWorkstation(tx, ty);
                if (workstation != null) {
                    snapshots.add(SettlementAssignmentSnapshot.forWorkstation(tx - minX, ty - minY, workstation));
                }
            }
        }
        return snapshots;
    }

    public static void restoreSettlementAssignments(Server server, Level level, int anchorX, int anchorY, List<SettlementAssignmentSnapshot> snapshots) {
        if (snapshots == null) {
            return;
        }
        for (SettlementAssignmentSnapshot snapshot : snapshots) {
            int tx = anchorX + snapshot.offsetX;
            int ty = anchorY + snapshot.offsetY;
            ServerSettlementData settlementData = SettlementsWorldData.getSettlementsData(server)
                    .getServerDataAtTile(level.getIdentifier(), tx, ty);
            if (settlementData == null) {
                continue;
            }
            if (snapshot.isWorkstation) {
                SettlementWorkstation workstation = settlementData.storageManager.assignWorkstation(tx, ty, false);
                if (workstation != null) {
                    workstation.recipes = snapshot.recipes;
                    new SettlementWorkstationEvent(settlementData, workstation).applyAndSendToClientsAt(level);
                }
            } else {
                SettlementInventory inventory = settlementData.storageManager.assignStorage(tx, ty, false);
                if (inventory != null) {
                    inventory.filter = snapshot.filter;
                    inventory.priority = snapshot.priority;
                    new SettlementSingleStorageEvent(settlementData, tx, ty).applyAndSendToClientsAt(level);
                }
            }
        }
    }
}