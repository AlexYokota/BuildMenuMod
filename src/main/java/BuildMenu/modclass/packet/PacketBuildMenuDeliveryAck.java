package BuildMenu.modclass.packet;

import BuildMenu.modclass.sync.BuildMenuReliableDeliveryManager;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuDeliveryAck extends Packet {

    public final long deliveryID;

    public PacketBuildMenuDeliveryAck(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.deliveryID = reader.getNextLong();
    }

    public PacketBuildMenuDeliveryAck(long deliveryID) {
        this.deliveryID = deliveryID;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextLong(deliveryID);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        BuildMenuReliableDeliveryManager.onAck(client, this.deliveryID);
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}