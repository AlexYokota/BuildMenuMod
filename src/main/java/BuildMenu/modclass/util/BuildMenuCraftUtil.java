package BuildMenu.modclass.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import necesse.engine.Settings;
import necesse.engine.registries.TileRegistry;
import necesse.engine.util.GameBlackboard;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.GameColor;
import necesse.gfx.fairType.FairColorChangeGlyph;
import necesse.gfx.fairType.FairType;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.gameTooltips.FairTypeTooltip;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.inventory.Inventory;
import necesse.inventory.InventoryRange;
import necesse.inventory.item.Item;
import necesse.inventory.item.placeableItem.bucketItem.InfiniteWaterBucketItem;
import necesse.inventory.item.placeableItem.tileItem.TileItem;
import necesse.inventory.recipe.CanCraft;
import necesse.inventory.recipe.Ingredient;
import necesse.inventory.recipe.Recipe;
import necesse.inventory.recipe.Recipes;
import necesse.level.maps.Level;

public class BuildMenuCraftUtil {

    public static class BlueprintCraftPlan {
        public final ArrayList<String> missingDescriptions;
        private final Ingredient[] combinedIngredients;

        private BlueprintCraftPlan(ArrayList<String> missingDescriptions, Ingredient[] combinedIngredients) {
            this.missingDescriptions = missingDescriptions;
            this.combinedIngredients = combinedIngredients;
        }

        public boolean isAffordable() {
            return this.missingDescriptions.isEmpty();
        }

        public void consume(Level level, PlayerMob player, List<InventoryRange> ranges) {
            Recipe.craftRange(this.combinedIngredients, level, player, ranges, null);
        }
    }

    public static BlueprintCraftPlan planBlueprintCraft(Level level, PlayerMob player, List<Ingredient> blueprintIngredients,
                                                          List<InventoryRange> ranges, boolean noCrafting) {
        Ingredient[] blueprintArray = blueprintIngredients.toArray(new Ingredient[0]);
        CanCraft directAvailability = Recipe.canCraftRange(blueprintArray, level, player, ranges, false, null);

        LinkedHashMap<String, Integer> combinedNeeded = new LinkedHashMap<>();
        ArrayList<String> missing = new ArrayList<>();

        for (int i = 0; i < blueprintArray.length; ++i) {
            Ingredient ingredient = blueprintArray[i];
            int needed = ingredient.getIngredientAmount();
            int have = Math.min(directAvailability.haveIngredients[i], needed);
            int shortfall = needed - have;

            if (have > 0) {
                combinedNeeded.merge(ingredient.ingredientStringID, have, Integer::sum);
            }
            if (shortfall <= 0) {
                continue;
            }
            if (noCrafting) {
                missing.add(ingredient.getDisplayName() + ": " + shortfall + " (" + needed + "/" + have + ")");
                continue;
            }
            Item targetItem = ingredient.getDisplayItem(null);
            Recipe bestRecipe = null;
            for (Recipe candidate : Recipes.getRecipesFromResult(targetItem.getID())) {
                if (bestRecipe == null) {
                    bestRecipe = candidate;
                }
                if (candidate.canCraftRange(level, player, ranges, false).canCraft()) {
                    bestRecipe = candidate;
                    break;
                }
            }
            if (bestRecipe == null) {
                missing.add(ingredient.getDisplayName() + ": " + shortfall + " (" + needed + "/" + have + ")");
                continue;
            }
            int craftsNeeded = (shortfall + bestRecipe.resultAmount - 1) / bestRecipe.resultAmount;
            for (Ingredient craftIngredient : bestRecipe.ingredients) {
                combinedNeeded.merge(craftIngredient.ingredientStringID, craftIngredient.getIngredientAmount() * craftsNeeded, Integer::sum);
            }
        }

        Ingredient[] combinedArray = new Ingredient[combinedNeeded.size()];
        int index = 0;
        for (Map.Entry<String, Integer> entry : combinedNeeded.entrySet()) {
            combinedArray[index++] = new Ingredient(entry.getKey(), entry.getValue());
        }

        if (missing.isEmpty()) {
            CanCraft combinedCheck = Recipe.canCraftRange(combinedArray, level, player, ranges, false, null);
            if (!combinedCheck.canCraft()) {
                for (int i = 0; i < combinedArray.length; ++i) {
                    int needed = combinedArray[i].getIngredientAmount();
                    int have = combinedCheck.haveIngredients[i];
                    if (have < needed) {
                        missing.add(combinedArray[i].getDisplayName() + ": " + (needed - have) + " (" + needed + "/" + have + ")");
                    }
                }
            }
        }

        return new BlueprintCraftPlan(missing, combinedArray);
    }

    public static boolean hasAnyRecipe(Item item) {
        return !Recipes.getRecipesFromResult(item.getID()).isEmpty();
    }

    private static boolean isFreeWaterPlacement(PlayerMob player, Item targetItem) {
        if (!(targetItem instanceof TileItem)) {
            return false;
        }
        if (((TileItem) targetItem).tileID != TileRegistry.waterID) {
            return false;
        }
        return hasInfiniteWaterBucket(player.getInv().main) || hasInfiniteWaterBucket(player.getInv().cloud);
    }

    private static boolean hasInfiniteWaterBucket(Inventory inventory) {
        for (int i = 0; i < inventory.getSize(); ++i) {
            if (inventory.isSlotClear(i)) {
                continue;
            }
            if (inventory.getItem(i).item instanceof InfiniteWaterBucketItem) {
                return true;
            }
        }
        return false;
    }

    public static boolean canDeductOneUnit(Level level, PlayerMob player, Item targetItem, List<InventoryRange> ranges, boolean noCrafting) {
        if (BuildMenuCraftUtil.isFreeWaterPlacement(player, targetItem)) {
            return true;
        }
        Ingredient[] directIngredient = Recipes.ingredientsFromScript("{{" + targetItem.getStringID() + ", 1}}");
        if (Recipe.canCraftRange(directIngredient, level, player, ranges, false, null).canCraft()) {
            return true;
        }
        if (noCrafting) {
            return false;
        }
        for (Recipe recipe : Recipes.getRecipesFromResult(targetItem.getID())) {
            if (recipe.canCraftRange(level, player, ranges, false).canCraft()) {
                return true;
            }
        }
        return false;
    }

    private static Recipe selectRecipe(Level level, PlayerMob player, Item targetItem, List<InventoryRange> ranges) {
        Recipe fallback = null;
        for (Recipe recipe : Recipes.getRecipesFromResult(targetItem.getID())) {
            if (fallback == null) {
                fallback = recipe;
            }
            if (recipe.canCraftRange(level, player, ranges, false).canCraft()) {
                return recipe;
            }
        }
        return fallback;
    }

    private static int computeCraftableAmount(Recipe recipe, CanCraft canCraft) {
        int executions = -1;
        for (int i = 0; i < recipe.ingredients.length; ++i) {
            Ingredient ingredient = recipe.ingredients[i];
            int needed = ingredient.getIngredientAmount();
            if (needed <= 0) {
                continue;
            }
            int have = canCraft.haveIngredients[i];
            int possible = have / needed;
            if (executions == -1 || possible < executions) {
                executions = possible;
            }
        }
        if (executions < 0) {
            executions = 0;
        }
        return executions * recipe.resultAmount;
    }

    public static int countAvailable(Level level, PlayerMob player, Item targetItem, List<InventoryRange> ranges) {
        Ingredient[] directIngredient = Recipes.ingredientsFromScript("{{" + targetItem.getStringID() + ", 1}}");
        CanCraft canCraft = Recipe.canCraftRange(directIngredient, level, player, ranges, true, null);
        return canCraft.haveIngredients[0];
    }

    public static int computeCraftableAmount(Level level, PlayerMob player, Item targetItem, List<InventoryRange> ranges, boolean noCrafting) {
        if (noCrafting || BuildMenuCraftUtil.isFreeWaterPlacement(player, targetItem)) {
            return 0;
        }
        Recipe recipe = BuildMenuCraftUtil.selectRecipe(level, player, targetItem, ranges);
        if (recipe == null) {
            return 0;
        }
        CanCraft canCraft = recipe.canCraftRange(level, player, ranges, true);
        return BuildMenuCraftUtil.computeCraftableAmount(recipe, canCraft);
    }

    public static GameTooltips getCostTooltip(Level level, PlayerMob player, Item targetItem, List<InventoryRange> ranges, GameBlackboard blackboard, boolean noCrafting) {
        if (BuildMenuCraftUtil.isFreeWaterPlacement(player, targetItem)) {
            return null;
        }
        if (noCrafting) {
            return null;
        }
        Recipe recipe = BuildMenuCraftUtil.selectRecipe(level, player, targetItem, ranges);
        if (recipe == null) {
            return null;
        }
        CanCraft canCraft = recipe.canCraftRange(level, player, ranges, true);
        int craftableAmount = BuildMenuCraftUtil.computeCraftableAmount(recipe, canCraft);
        ListGameTooltips tooltips = new ListGameTooltips();
        tooltips.add(BuildMenuCraftUtil.buildCostLabel(craftableAmount));
        for (int i = 0; i < recipe.ingredients.length; ++i) {
            Ingredient ingredient = recipe.ingredients[i];
            tooltips.add(ingredient.getTooltips(canCraft.haveIngredients[i], true, recipe.getIngredientItemFilter()));
        }
        return tooltips;
    }

    public static GameTooltips buildOwnedCountTooltip(int owned) {
        FontOptions fontOptions = new FontOptions(Settings.tooltipTextSize).outline();
        FairType fairType = new FairType();
        fairType.append(new FairColorChangeGlyph(GameColor.ITEM_EPIC));
        fairType.append(fontOptions, owned + "x");
        fairType.append(new FairColorChangeGlyph(GameColor.WHITE));
        fairType.append(fontOptions, " (owned)");
        return new FairTypeTooltip(fairType, 10);
    }

    private static GameTooltips buildCostLabel(int craftableAmount) {
        FontOptions fontOptions = new FontOptions(Settings.tooltipTextSize).outline();
        FairType fairType = new FairType();
        fairType.append(fontOptions, "Cost (");
        fairType.append(new FairColorChangeGlyph(GameColor.ITEM_EPIC));
        fairType.append(fontOptions, craftableAmount + "x");
        fairType.append(new FairColorChangeGlyph(GameColor.WHITE));
        fairType.append(fontOptions, "):");
        return new FairTypeTooltip(fairType, 10);
    }

    public static GameTooltips buildOwnedCraftableTooltip(int owned, int craftable) {
        FontOptions fontOptions = new FontOptions(Settings.tooltipTextSize).outline();
        FairType fairType = new FairType();
        fairType.append(fontOptions, "(");
        fairType.append(new FairColorChangeGlyph(GameColor.ITEM_EPIC));
        fairType.append(fontOptions, owned + "x");
        fairType.append(new FairColorChangeGlyph(GameColor.WHITE));
        fairType.append(fontOptions, " + ");
        fairType.append(new FairColorChangeGlyph(GameColor.ITEM_EPIC));
        fairType.append(fontOptions, craftable + "x");
        fairType.append(new FairColorChangeGlyph(GameColor.WHITE));
        fairType.append(fontOptions, ")");
        return new FairTypeTooltip(fairType, 10);
    }

    public static boolean tryDeductOneUnit(Level level, PlayerMob player, Item targetItem, List<InventoryRange> ranges, boolean noCrafting) {
        if (BuildMenuCraftUtil.isFreeWaterPlacement(player, targetItem)) {
            return true;
        }
        Ingredient[] directIngredient = Recipes.ingredientsFromScript("{{" + targetItem.getStringID() + ", 1}}");
        CanCraft direct = Recipe.canCraftRange(directIngredient, level, player, ranges, false, null);
        if (direct.canCraft()) {
            Recipe.craftRange(directIngredient, level, player, ranges, null);
            return true;
        }
        if (noCrafting) {
            return false;
        }
        for (Recipe recipe : Recipes.getRecipesFromResult(targetItem.getID())) {
            CanCraft canCraft = recipe.canCraftRange(level, player, ranges, false);
            if (canCraft.canCraft()) {
                recipe.craftRange(level, player, ranges);
                return true;
            }
        }
        return false;
    }
}