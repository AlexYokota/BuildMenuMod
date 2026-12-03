package BuildMenu.modclass.packet;

import BuildMenu.modclass.blueprint.BuildMenuBlueprint;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintStore;
import BuildMenu.modclass.sync.BuildMenuReliableDeliveryManager;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuBlueprintPreviewRequest extends Packet {

    public final int blueprintID;

    public PacketBuildMenuBlueprintPreviewRequest(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.blueprintID = reader.getNextInt();
    }

    public PacketBuildMenuBlueprintPreviewRequest(int blueprintID) {
        this.blueprintID = blueprintID;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(blueprintID);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        BuildMenuBlueprint blueprint = BuildMenuBlueprintStore.getBlueprint(client.playerMob, this.blueprintID);
        if (blueprint == null || blueprint.previewImage == null || blueprint.previewImage.isEmpty()) {
            return;
        }
        BuildMenuReliableDeliveryManager.sendBlueprintPreview(client, this.blueprintID, blueprint.previewImage);
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}