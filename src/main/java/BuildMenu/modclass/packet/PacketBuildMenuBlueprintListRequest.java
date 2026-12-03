package BuildMenu.modclass.packet;

import BuildMenu.modclass.blueprint.BuildMenuBlueprintStore;
import BuildMenu.modclass.sync.BuildMenuReliableDeliveryManager;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuBlueprintListRequest extends Packet {

    public PacketBuildMenuBlueprintListRequest(byte[] data) {
        super(data);
    }

    public PacketBuildMenuBlueprintListRequest() {
        new PacketWriter(this);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        BuildMenuReliableDeliveryManager.sendBlueprintSync(client, BuildMenuBlueprintStore.getBlueprints(client.playerMob));
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}