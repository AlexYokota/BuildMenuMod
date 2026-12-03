package BuildMenu.modclass.packet;

import java.util.HashSet;
import BuildMenu.modclass.util.BuildMenuRecipeUnlockStore;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

public class PacketBuildMenuRecipeUnlockUpload extends Packet {

    public final long requestID;
    public final HashSet<Integer> recipeHashes;

    public PacketBuildMenuRecipeUnlockUpload(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.requestID = reader.getNextLong();
        int count = reader.getNextShortUnsigned();
        this.recipeHashes = new HashSet<>();
        for (int i = 0; i < count; ++i) {
            this.recipeHashes.add(reader.getNextInt());
        }
    }

    public PacketBuildMenuRecipeUnlockUpload(long requestID, HashSet<Integer> recipeHashes) {
        this.requestID = requestID;
        this.recipeHashes = recipeHashes;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextLong(requestID);
        writer.putNextShortUnsigned(recipeHashes.size());
        for (int hash : recipeHashes) {
            writer.putNextInt(hash);
        }
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        BuildMenuRecipeUnlockStore.addUnlocks(client.playerMob, this.recipeHashes);
        client.sendPacket(new PacketBuildMenuRequestAck(this.requestID));
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}