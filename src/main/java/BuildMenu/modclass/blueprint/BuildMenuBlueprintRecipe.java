package BuildMenu.modclass.blueprint;

import java.util.ArrayList;
import java.util.List;
import BuildMenu.modclass.util.BuildMenuCraftUtil;
import necesse.engine.registries.ItemRegistry;
import necesse.entity.Entity;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.gfx.gameTooltips.StringTooltips;
import necesse.inventory.InventoryItem;
import necesse.inventory.InventoryRange;
import necesse.inventory.recipe.Ingredient;
import necesse.level.maps.Level;

public class BuildMenuBlueprintRecipe {
    public ArrayList<Ingredient> ingredients = new ArrayList<>();

    private static final String INFINITE_WATER_BUCKET_STRING_ID = "infinitewaterbucket";

    public boolean requiresInfiniteWaterBucket = false;

    public void addIngredient(Ingredient ingredient) {
        this.ingredients.add(ingredient);
    }

    private boolean hasInfiniteWaterBucket(PlayerMob player) {
        return player.getInv().getAmount(ItemRegistry.getItem(INFINITE_WATER_BUCKET_STRING_ID), false, true, false, false, "blueprintrecipecheck") > 0;
    }

    public BuildMenuCraftUtil.BlueprintCraftPlan planCraft(Level level, PlayerMob player, List<InventoryRange> ranges, boolean noCrafting) {
        BuildMenuCraftUtil.BlueprintCraftPlan plan = BuildMenuCraftUtil.planBlueprintCraft(level, player, this.ingredients, ranges, noCrafting);
        if (this.requiresInfiniteWaterBucket && !this.hasInfiniteWaterBucket(player)) {
            plan.missingDescriptions.add(new Ingredient(INFINITE_WATER_BUCKET_STRING_ID, 1).getDisplayName() + " (required to place water, not consumed)");
        }
        return plan;
    }

    public void undoBuildMaterials(PlayerMob player) {
        for (Ingredient ingredient : this.ingredients) {
            player.getInv().addItemsDropRemaining(new InventoryItem(ingredient.getDisplayItem(null), ingredient.getIngredientAmount()), "undoblueprint", (Entity) player, false, false);
        }
    }

    public GameTooltips getTooltip(PlayerMob player) {
        ListGameTooltips tooltips = new ListGameTooltips();
        for (Ingredient ingredient : this.ingredients) {
            int amount = player.getInv().getAmount(ingredient.getDisplayItem(null), false, false, false, false, "craftcheck");
            tooltips.add(ingredient.getTooltips(amount, true, null));
        }
        if (this.requiresInfiniteWaterBucket) {
            boolean owned = this.hasInfiniteWaterBucket(player);
            String label = new Ingredient(INFINITE_WATER_BUCKET_STRING_ID, 1).getDisplayName();
            tooltips.add(new StringTooltips(owned ? label + " (owned)" : label + " (required, not consumed)"));
        }
        return tooltips;
    }
}