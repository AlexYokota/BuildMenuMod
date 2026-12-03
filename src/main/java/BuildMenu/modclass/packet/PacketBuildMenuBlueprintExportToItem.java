package BuildMenu.modclass.packet;

import BuildMenu.modclass.blueprint.BuildMenuBlueprint;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintStore;
import BuildMenu.modclass.item.BuildMenuBlueprintItem;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.entity.Entity;
import necesse.inventory.InventoryItem;

public class PacketBuildMenuBlueprintExportToItem extends Packet {

    public final int blueprintID;

    public PacketBuildMenuBlueprintExportToItem(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.blueprintID = reader.getNextInt();
    }

    public PacketBuildMenuBlueprintExportToItem(int blueprintID) {
        this.blueprintID = blueprintID;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(blueprintID);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        BuildMenuBlueprint blueprint = BuildMenuBlueprintStore.getBlueprint(client.playerMob, this.blueprintID);
        if (blueprint == null || blueprint.script == null || blueprint.script.isEmpty()) {
            return;
        }
        InventoryItem newItem = new InventoryItem("buildmenublueprintitem", 1);
        newItem.getGndData().setString(BuildMenuBlueprintItem.GND_SCRIPT_KEY, blueprint.script);
        newItem.getGndData().setString(BuildMenuBlueprintItem.GND_NAME_KEY, blueprint.name);
        BuildMenuBlueprintItem.writePreviewImage(newItem, blueprint.previewImage);
        client.playerMob.getInv().addItemsDropRemaining(newItem, "buildmenublueprintexport", (Entity) client.playerMob, false, false);
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}