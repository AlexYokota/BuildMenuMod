package BuildMenu.modclass.packet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import BuildMenu.modclass.tool.BuildMenuPasteGameTool;
import BuildMenu.modclass.tool.BuildMenuPlaceGameTool;
import BuildMenu.modclass.ui.BuildingMenuForm;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.inventory.Inventory;
import necesse.inventory.InventoryRange;
import necesse.level.maps.levelData.settlementData.SettlementInventory;

public class PacketBuildMenuStorageSnapshot extends Packet {

    public final List<InventoryRange> storageRanges;

    public PacketBuildMenuStorageSnapshot(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.storageRanges = reader.getNextCollection(ArrayList::new, () -> {
            int startSlot = reader.getNextInt();
            int endSlot = reader.getNextInt();
            Packet contentPacket = reader.getNextContentPacket();
            Inventory inventory = Inventory.getInventory(contentPacket);
            return new InventoryRange(inventory, startSlot, endSlot);
        });
    }

    public PacketBuildMenuStorageSnapshot(Collection<SettlementInventory> storages) {
        ArrayList<InventoryRange> ranges = new ArrayList<>();
        for (SettlementInventory storage : storages) {
            InventoryRange range = storage.getInventoryRange();
            if (range != null) {
                ranges.add(range);
            }
        }
        this.storageRanges = ranges;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextCollection(ranges, range -> {
            writer.putNextInt(range.startSlot);
            writer.putNextInt(range.endSlot);
            writer.putNextContentPacket(range.inventory.getContentPacket());
        });
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
        BuildingMenuForm.onStorageSnapshot(this.storageRanges);
        BuildMenuPasteGameTool.onStorageSnapshot(this.storageRanges);
        BuildMenuPlaceGameTool.onStorageSnapshot(this.storageRanges);
    }
}