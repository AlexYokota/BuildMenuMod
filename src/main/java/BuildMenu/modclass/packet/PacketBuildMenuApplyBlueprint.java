package BuildMenu.modclass.packet;

import BuildMenu.modclass.tool.BuildMenuToolUtil;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintPreset;
import BuildMenu.modclass.util.BuildMenuCraftUtil;
import BuildMenu.modclass.util.BuildMenuInventoryUtil;
import BuildMenu.modclass.util.BuildMenuRequestDedupUtil;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.packet.PacketRegionData;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.inventory.InventoryRange;
import necesse.inventory.item.Item;
import necesse.level.maps.Level;
import necesse.level.maps.regionSystem.Region;

public class PacketBuildMenuApplyBlueprint extends Packet {
    public final long requestID;
    public final int levelIdentifierHashCode;
    public final int tileX;
    public final int tileY;
    public final boolean replaceFullSquare;
    public final boolean dropNaturalTiles;
    public final boolean noCrafting;
    public final String script;

    public PacketBuildMenuApplyBlueprint(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.requestID = reader.getNextLong();
        this.levelIdentifierHashCode = reader.getNextInt();
        this.tileX = reader.getNextInt();
        this.tileY = reader.getNextInt();
        this.replaceFullSquare = reader.getNextBoolean();
        this.dropNaturalTiles = reader.getNextBoolean();
        this.noCrafting = reader.getNextBoolean();
        this.script = reader.getNextStringLong();
    }

    public PacketBuildMenuApplyBlueprint(long requestID, Level level, int tileX, int tileY, boolean replaceFullSquare, boolean dropNaturalTiles, boolean noCrafting, String script) {
        this.requestID = requestID;
        this.levelIdentifierHashCode = level.getIdentifierHashCode();
        this.tileX = tileX;
        this.tileY = tileY;
        this.replaceFullSquare = replaceFullSquare;
        this.dropNaturalTiles = dropNaturalTiles;
        this.noCrafting = noCrafting;
        this.script = script == null ? "" : script;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextLong(requestID);
        writer.putNextInt(this.levelIdentifierHashCode);
        writer.putNextInt(tileX);
        writer.putNextInt(tileY);
        writer.putNextBoolean(replaceFullSquare);
        writer.putNextBoolean(dropNaturalTiles);
        writer.putNextBoolean(noCrafting);
        writer.putNextStringLong(this.script);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        if (!BuildMenuRequestDedupUtil.isProcessed(client, this.requestID)) {
            this.applyBlueprint(server, client);
            BuildMenuRequestDedupUtil.markProcessed(client, this.requestID, 0L);
        }
        client.sendPacket(new PacketBuildMenuRequestAck(this.requestID));
    }

    private void applyBlueprint(Server server, ServerClient client) {
        Level level = server.world.getLevel(client);
        if (level == null || level.getIdentifierHashCode() != this.levelIdentifierHashCode) {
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
        if (!preset.canApplyToLevel(level, this.tileX, this.tileY)) {
            return;
        }

        List<InventoryRange> ranges = BuildMenuInventoryUtil.buildAvailabilityRanges(level, client.playerMob, this.tileX, this.tileY);
        BuildMenuCraftUtil.BlueprintCraftPlan plan = preset.recipe.planCraft(level, client.playerMob, ranges, this.noCrafting);
        if (!plan.isAffordable()) {
            return;
        }

        BuildMenuBlueprintPreset.PastePreparation prep = preset.prepareForPaste(level, this.tileX, this.tileY, this.replaceFullSquare, this.dropNaturalTiles);
        for (Map.Entry<Item, Integer> entry : BuildMenuToolUtil.computeRedundantPlacementDrops(
                level, preset, this.tileX, this.tileY).entrySet()) {
            prep.drops.merge(entry.getKey(), entry.getValue(), Integer::sum);
        }

        level.startDirtyRegionTracking();
        prep.effectivePreset.applyToLevel(level, this.tileX, this.tileY);

        HashSet<Region> touchedRegions = new HashSet<>();
        for (int ty = 0; ty < preset.height; ++ty) {
            for (int tx = 0; tx < preset.width; ++tx) {
                Region region = level.regionManager.getRegionByTile(this.tileX + tx, this.tileY + ty, true);
                if (touchedRegions.add(region)) {
                    level.addDirtyRegion(region);
                }
            }
        }
        level.runDirtyRegionSync();
        for (Region region : touchedRegions) {
            PacketRegionData regionPacket = new PacketRegionData(region);
            level.getServer().network.sendPacket((Packet) regionPacket, client);
        }

        plan.consume(level, client.playerMob, ranges);
        BuildMenuToolUtil.grantMergedDrops(client.playerMob, prep.drops);
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}