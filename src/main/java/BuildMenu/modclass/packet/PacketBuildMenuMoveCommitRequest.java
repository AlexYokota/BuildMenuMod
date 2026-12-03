package BuildMenu.modclass.packet;

import java.util.HashSet;
import java.util.Map;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintPreset;
import BuildMenu.modclass.tool.BuildMenuToolUtil;
import BuildMenu.modclass.util.BuildMenuMoveStateUtil;
import BuildMenu.modclass.util.BuildMenuRequestDedupUtil;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.packet.PacketRegionData;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.inventory.item.Item;
import necesse.level.maps.Level;
import necesse.level.maps.regionSystem.Region;

public class PacketBuildMenuMoveCommitRequest extends Packet {

    public final long requestID;
    public final int levelIdentifierHashCode;
    public final int targetTileX;
    public final int targetTileY;
    public final String script;

    public PacketBuildMenuMoveCommitRequest(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.requestID = reader.getNextLong();
        this.levelIdentifierHashCode = reader.getNextInt();
        this.targetTileX = reader.getNextInt();
        this.targetTileY = reader.getNextInt();
        this.script = reader.getNextStringLong();
    }

    public PacketBuildMenuMoveCommitRequest(long requestID, Level level, int targetTileX, int targetTileY, String script) {
        this.requestID = requestID;
        this.levelIdentifierHashCode = level.getIdentifierHashCode();
        this.targetTileX = targetTileX;
        this.targetTileY = targetTileY;
        this.script = script == null ? "" : script;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextLong(requestID);
        writer.putNextInt(this.levelIdentifierHashCode);
        writer.putNextInt(targetTileX);
        writer.putNextInt(targetTileY);
        writer.putNextStringLong(this.script);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        if (!BuildMenuRequestDedupUtil.isProcessed(client, this.requestID)) {
            this.commitMove(server, client);
            BuildMenuRequestDedupUtil.markProcessed(client, this.requestID, 0L);
        }
        client.sendPacket(new PacketBuildMenuRequestAck(this.requestID));
    }

    private void commitMove(Server server, ServerClient client) {
        BuildMenuMoveStateUtil.PendingMoveGroup group = BuildMenuMoveStateUtil.getPending(client);
        if (group == null || group.levelIdentifierHashCode != this.levelIdentifierHashCode) {
            return;
        }
        Level level = server.world.getLevel(client);
        if (level == null || level.getIdentifierHashCode() != this.levelIdentifierHashCode) {
            return;
        }
        if (this.script == null || this.script.isEmpty()) {
            return;
        }

        BuildMenuBlueprintPreset preset;
        try {
            preset = new BuildMenuBlueprintPreset(this.script);
        } catch (Exception ex) {
            return;
        }
        if (!preset.hasContent()) {
            return;
        }

        BuildMenuBlueprintPreset.PastePreparation prep = preset.prepareForPaste(level, this.targetTileX, this.targetTileY, false, false);
        for (Map.Entry<Item, Integer> entry : BuildMenuToolUtil.computeRedundantPlacementDrops(
                level, preset, this.targetTileX, this.targetTileY).entrySet()) {
            prep.drops.merge(entry.getKey(), entry.getValue(), Integer::sum);
        }

        level.startDirtyRegionTracking();
        prep.effectivePreset.applyToLevel(level, this.targetTileX, this.targetTileY);

        HashSet<Region> touchedRegions = new HashSet<>();
        for (int ty = 0; ty < preset.height; ++ty) {
            for (int tx = 0; tx < preset.width; ++tx) {
                Region region = level.regionManager.getRegionByTile(this.targetTileX + tx, this.targetTileY + ty, true);
                if (touchedRegions.add(region)) {
                    level.addDirtyRegion(region);
                }
            }
        }
        level.runDirtyRegionSync();
        for (Region region : touchedRegions) {
            level.getServer().network.sendPacket(new PacketRegionData(region), client);
        }

        BuildMenuMoveStateUtil.restoreSettlementAssignments(server, level, this.targetTileX, this.targetTileY, group.settlementSnapshots);

        BuildMenuToolUtil.grantMergedDrops(client.playerMob, prep.drops);
        BuildMenuMoveStateUtil.cancelPending(client);
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}