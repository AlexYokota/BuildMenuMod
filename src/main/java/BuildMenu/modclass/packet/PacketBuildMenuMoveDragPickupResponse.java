package BuildMenu.modclass.packet;

import BuildMenu.modclass.tool.BuildMenuMoveGameTool;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuMoveDragPickupResponse extends Packet {

    public final long deliveryID;
    public final String script;

    public PacketBuildMenuMoveDragPickupResponse(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.deliveryID = reader.getNextLong();
        this.script = reader.getNextStringLong();
    }

    public PacketBuildMenuMoveDragPickupResponse(long deliveryID, String script) {
        this.deliveryID = deliveryID;
        this.script = script == null ? "" : script;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextLong(deliveryID);
        writer.putNextStringLong(this.script);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
        BuildMenuMoveGameTool.onDragPickupResponse(this.script);
        client.network.sendPacket(new PacketBuildMenuDeliveryAck(this.deliveryID));
    }
}