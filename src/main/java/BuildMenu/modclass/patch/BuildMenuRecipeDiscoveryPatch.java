package BuildMenu.modclass.patch;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.inventory.container.Container;
import necesse.inventory.container.ContainerRecipe;
import necesse.inventory.recipe.Tech;
import net.bytebuddy.asm.Advice;

@ModMethodPatch(target = Container.class, name = "streamRecipes", arguments = {Tech[].class})
public class BuildMenuRecipeDiscoveryPatch {

    @Advice.OnMethodExit
    static void onExit(@Advice.Return(readOnly = false) Stream<ContainerRecipe> result) {
        List<ContainerRecipe> materialized = result.collect(Collectors.toList());
        BuildMenuRecipeDiscoveryPatchLogic.apply(materialized);
        result = materialized.stream();
    }
}