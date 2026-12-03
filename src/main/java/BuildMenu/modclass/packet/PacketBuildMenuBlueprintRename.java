package BuildMenu.modclass.packet;

import BuildMenu.modclass.blueprint.BuildMenuBlueprintStore;
import BuildMenu.modclass.sync.BuildMenuReliableDeliveryManager;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuBlueprintRename extends Packet {

    public final int blueprintID;
    public final String newName;

    public PacketBuildMenuBlueprintRename(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.blueprintID = reader.getNextInt();
        this.newName = reader.getNextStringLong();
    }

    public PacketBuildMenuBlueprintRename(int blueprintID, String newName) {
        this.blueprintID = blueprintID;
        this.newName = newName;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(blueprintID);
        writer.putNextStringLong(newName);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        if (this.newName == null) {
            return;
        }
        if (BuildMenuBlueprintStore.rename(client.playerMob, this.blueprintID, this.newName.trim())) {
            BuildMenuReliableDeliveryManager.sendBlueprintSync(client, BuildMenuBlueprintStore.getBlueprints(client.playerMob));
        }
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}