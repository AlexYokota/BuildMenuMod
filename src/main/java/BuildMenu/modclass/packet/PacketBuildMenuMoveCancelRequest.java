package BuildMenu.modclass.packet;

import java.util.HashSet;
import java.util.Map;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintPreset;
import BuildMenu.modclass.tool.BuildMenuToolUtil;
import BuildMenu.modclass.util.BuildMenuMoveStateUtil;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.packet.PacketRegionData;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.inventory.item.Item;
import necesse.level.maps.Level;
import necesse.level.maps.regionSystem.Region;

public class PacketBuildMenuMoveCancelRequest extends Packet {

    public PacketBuildMenuMoveCancelRequest(byte[] data) {
        super(data);
    }

    public PacketBuildMenuMoveCancelRequest() {
        new PacketWriter(this);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        BuildMenuMoveStateUtil.PendingMoveGroup group = BuildMenuMoveStateUtil.cancelPending(client);
        if (group == null) {
            return;
        }
        Level level = server.world.getLevel(client);
        if (level == null || level.getIdentifierHashCode() != group.levelIdentifierHashCode) {
            return;
        }
        if (group.originalScript == null || group.originalScript.isEmpty()) {
            return;
        }

        BuildMenuBlueprintPreset preset;
        try {
            preset = new BuildMenuBlueprintPreset(group.originalScript);
        } catch (Exception ex) {
            return;
        }
        if (!preset.hasContent()) {
            return;
        }

        BuildMenuBlueprintPreset.PastePreparation prep = preset.prepareForPaste(level, group.originalTileX, group.originalTileY, false, false);
        for (Map.Entry<Item, Integer> entry : BuildMenuToolUtil.computeRedundantPlacementDrops(
                level, preset, group.originalTileX, group.originalTileY).entrySet()) {
            prep.drops.merge(entry.getKey(), entry.getValue(), Integer::sum);
        }

        level.startDirtyRegionTracking();
        prep.effectivePreset.applyToLevel(level, group.originalTileX, group.originalTileY);

        HashSet<Region> touchedRegions = new HashSet<>();
        for (int ty = 0; ty < preset.height; ++ty) {
            for (int tx = 0; tx < preset.width; ++tx) {
                Region region = level.regionManager.getRegionByTile(group.originalTileX + tx, group.originalTileY + ty, true);
                if (touchedRegions.add(region)) {
                    level.addDirtyRegion(region);
                }
            }
        }
        level.runDirtyRegionSync();
        for (Region region : touchedRegions) {
            level.getServer().network.sendPacket(new PacketRegionData(region), client);
        }

        BuildMenuMoveStateUtil.restoreSettlementAssignments(server, level, group.originalTileX, group.originalTileY, group.settlementSnapshots);

        BuildMenuToolUtil.grantMergedDrops(client.playerMob, prep.drops);
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}