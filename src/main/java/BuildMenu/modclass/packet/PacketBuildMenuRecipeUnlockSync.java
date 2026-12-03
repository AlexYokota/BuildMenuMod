package BuildMenu.modclass.packet;

import java.util.HashSet;
import BuildMenu.modclass.util.BuildMenuRecipeUnlockClientUtil;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuRecipeUnlockSync extends Packet {

    public final long deliveryID;
    public final HashSet<Integer> recipeHashes;

    public PacketBuildMenuRecipeUnlockSync(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.deliveryID = reader.getNextLong();
        int count = reader.getNextShortUnsigned();
        this.recipeHashes = new HashSet<>();
        for (int i = 0; i < count; ++i) {
            this.recipeHashes.add(reader.getNextInt());
        }
    }

    public PacketBuildMenuRecipeUnlockSync(long deliveryID, HashSet<Integer> recipeHashes) {
        this.deliveryID = deliveryID;
        this.recipeHashes = recipeHashes;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextLong(deliveryID);
        writer.putNextShortUnsigned(recipeHashes.size());
        for (int hash : recipeHashes) {
            writer.putNextInt(hash);
        }
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
        BuildMenuRecipeUnlockClientUtil.onSyncReceived(this.recipeHashes);
        client.network.sendPacket(new PacketBuildMenuDeliveryAck(this.deliveryID));
    }
}