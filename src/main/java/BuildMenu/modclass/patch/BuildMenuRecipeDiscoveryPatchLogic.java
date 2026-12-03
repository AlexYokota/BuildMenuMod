package BuildMenu.modclass.patch;

import java.util.List;
import BuildMenu.modclass.util.BuildMenuRecipeUnlockClientUtil;
import necesse.inventory.container.ContainerRecipe;

public class BuildMenuRecipeDiscoveryPatchLogic {

    public static void apply(List<ContainerRecipe> recipes) {
        for (ContainerRecipe containerRecipe : recipes) {
            BuildMenuRecipeUnlockClientUtil.onRecipeSeen(containerRecipe.recipe.getRecipeHash());
        }
    }
}