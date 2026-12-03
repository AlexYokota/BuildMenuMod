package BuildMenu.modclass.sync;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import BuildMenu.modclass.packet.PacketBuildMenuStorageSnapshot;
import necesse.engine.network.server.ServerClient;
import necesse.inventory.InventoryRange;
import necesse.inventory.InventoryUpdateListener;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.SettlementInventory;

public class BuildMenuStorageSyncManager {

    private static final long CONTENT_SYNC_INTERVAL_MS = 500L;
    private static final long STRUCTURE_REFRESH_INTERVAL_MS = 5000L;

    private static final HashMap<ServerClient, Subscription> subscriptions = new HashMap<>();

    private static class Subscription {
        final ServerSettlementData data;
        final HashMap<SettlementInventory, InventoryUpdateListener> listeners = new HashMap<>();
        boolean pendingContentSync;
        long lastContentSyncTime;
        long lastStructureRefreshTime;

        Subscription(ServerSettlementData data) {
            this.data = data;
        }
    }

    public static void subscribe(ServerClient client, ServerSettlementData data) {
        BuildMenuStorageSyncManager.unsubscribe(client);
        Subscription subscription = new Subscription(data);
        subscriptions.put(client, subscription);
        BuildMenuStorageSyncManager.refreshListeners(subscription);
        subscription.lastStructureRefreshTime = System.currentTimeMillis();
        BuildMenuStorageSyncManager.sendSnapshot(client, subscription);
    }

    public static void unsubscribe(ServerClient client) {
        Subscription subscription = subscriptions.remove(client);
        if (subscription == null) {
            return;
        }
        for (InventoryUpdateListener listener : subscription.listeners.values()) {
            listener.dispose();
        }
        subscription.listeners.clear();
    }

    private static void refreshListeners(Subscription subscription) {
        HashSet<SettlementInventory> current = new HashSet<>(subscription.data.storageManager.getStorage());
        Iterator<Map.Entry<SettlementInventory, InventoryUpdateListener>> iterator =
                subscription.listeners.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<SettlementInventory, InventoryUpdateListener> entry = iterator.next();
            if (!current.contains(entry.getKey())) {
                entry.getValue().dispose();
                iterator.remove();
            }
        }
        for (SettlementInventory inventory : current) {
            if (subscription.listeners.containsKey(inventory)) {
                continue;
            }
            InventoryRange range = inventory.getInventoryRange();
            if (range == null) {
                continue;
            }
            InventoryUpdateListener listener = new InventoryUpdateListener() {
                @Override
                public void onSlotUpdate(int slot) {
                    subscription.pendingContentSync = true;
                }

                @Override
                public boolean isDisposed() {
                    return false;
                }
            };
            range.inventory.addSlotUpdateListener(listener);
            subscription.listeners.put(inventory, listener);
        }
    }

    public static void tick() {
        if (subscriptions.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Map.Entry<ServerClient, Subscription> entry : subscriptions.entrySet()) {
            Subscription subscription = entry.getValue();
            if (now - subscription.lastStructureRefreshTime >= STRUCTURE_REFRESH_INTERVAL_MS) {
                subscription.lastStructureRefreshTime = now;
                BuildMenuStorageSyncManager.refreshListeners(subscription);
                subscription.pendingContentSync = true;
            }
            if (!subscription.pendingContentSync) {
                continue;
            }
            if (now - subscription.lastContentSyncTime < CONTENT_SYNC_INTERVAL_MS) {
                continue;
            }
            BuildMenuStorageSyncManager.sendSnapshot(entry.getKey(), subscription);
        }
    }

    private static void sendSnapshot(ServerClient client, Subscription subscription) {
        subscription.pendingContentSync = false;
        subscription.lastContentSyncTime = System.currentTimeMillis();
        client.sendPacket(new PacketBuildMenuStorageSnapshot(subscription.listeners.keySet()));
    }
}