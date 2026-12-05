<h1>
  <img src="preview.png" width="72" align="middle" alt="Build Menu icon">
  Build Menu
</h1>

An in-game build menu for Necesse: place whole areas, copy and paste blueprints, and build straight from your settlement's storage.<br>
**[Steam Workshop](https://steamcommunity.com/sharedfiles/filedetails/?id=3788439464)** · Java · Gradle

## Overview

Building in Necesse usually means digging through inventories and placing every object by hand. Build Menu puts everything you can build into one searchable menu and adds the tools that large builds need: area placement, move, delete, pipette and blueprints. Materials come from your inventory and your settlement's storage, and missing items are crafted for you when a recipe allows it.

![The main build menu with category tabs, search and the tool buttons](preview1.png)

*The main menu: category tabs on the left, search and filters at the top, and the tool buttons in the top row.*

![The blueprint window with a generated preview and material list](preview2.png)

*The blueprint window: a preview picture of the copied area, the materials it needs, and the paste, export and delete buttons.*

## Features

- **Searchable build menu.** Every buildable tile and object in one window, sorted into category tabs, with a search box and an "Only buildable" filter that shows what you can afford right now.
- **Area placement.** Pick an item and drag a rectangle to place it across a whole area. Rotate with a hotkey, hold Shift to rotate the other way.
- **Pipette.** Pick up whatever is under the cursor to start placing it, and cycle through the layers of a tile.
- **Move.** Select an area, pick it up, rotate or mirror it and put it down somewhere else.
- **Delete.** Remove objects or tiles across a dragged area.
- **Blueprints.** Copy an area into a named blueprint with a generated preview and a list of the materials it needs. Choose which layers to include (liquids, natural terrain, tiles, objects and wiring, with liquids and terrain off by default) and paste it anywhere, rotated or mirrored. By default, empty tiles in a blueprint leave the existing build untouched, so you can layer different decorations onto the same room layout. "Replace Full Square" overwrites the whole area instead. Blueprints are saved with your character.
- **Export and import.** Export blueprints to text files and import them in any new game, or export one as an item, hand it to another player and they import it with a right click.
- **Materials handled for you.** Items are taken from your inventory and, optionally, from the storages that belong to your settlement. If an item is missing but its recipe can be crafted from what you have, it is crafted on the fly. "No Crafting" turns that off, and pasting a blueprint lists any missing materials first.
- **Respects progression.** A recipe unlocks when a workstation that can craft it has been added to your settlement, and once it has been seen, the item appears in the menu. A config switch turns the check off.
- **Works with other mods.** Placeable objects and tiles from other mods show up automatically, in the categories their authors chose, or under "No Category".
- **Built for multiplayer.** Every action is a request that the server validates.
- **Rebindable hotkeys.** Open the menu, open the blueprints, rotate and mirror horizontally or vertically.

It only works on structures and tiles that players placed, not on pre-placed world content, by design. The game records that something was placed by a player but not which player, so in multiplayer everyone can move or delete each other's builds.

## How it works

The mod is a client-side interface on top of a server that makes every decision. The tools never change the world themselves: they send a request, and the server checks it, applies it and tells the nearby players.

### Server-authoritative actions

Placing, deleting, moving and pasting are each a small request packet. The server re-validates the request with the game's own placement rules (`canPlace`, `placeObject`), takes the materials, changes the world and sends the vanilla place packets to the players in range. Because it runs the game's own placement code, everything built through the menu behaves exactly like something placed by hand.

### Reliable requests

This layer exists because of a real problem. The game's packet transfer had issues with blueprints above a certain size: on dedicated servers, the larger the packet, the less likely it was to arrive, and a blueprint sometimes had to be saved 5 to 10 times before the server finally received it. The embedded preview screenshot was the main cause, but a large enough blueprint could run into it even without one.

So each request carries an ID, and the client resends it every 1.2 seconds, up to five attempts, until the server acknowledges it. The server remembers the most recent request IDs per player and ignores repeats, so a resent request can never place an object or charge materials twice. The same pattern runs in the other direction for results the interface depends on: the blueprint list, move pickups, previews and recipe unlocks.

The blueprint script and its preview image also travel separately. The script is sent and acknowledged first, and the much larger preview follows as its own acknowledged upload, so a lost preview can never cost you the blueprint itself. If the preview never gets through, the blueprint is kept and the preview stays available on your own device.

This way, even if the preview image sync fails, the user would only notice it after launching the game on a different device or reinstalling the game after completely deleting it and all the data, as otherwise the local backup version takes precedence.

```mermaid
sequenceDiagram
    participant Client
    participant Server
    participant Nearby as Nearby players
    Client->>Server: Place request (request ID, item, position, rotation)
    Note right of Server: Ignore if this request ID was already handled
    Note right of Server: Validate with the game's placement rules
    Note right of Server: Take materials, craft if needed, place the object
    Server-->>Client: Acknowledge (request ID)
    Server-->>Nearby: Vanilla place packet
    Note over Client,Server: No acknowledgement within 1.2 s:<br/>resend the same request ID, up to 5 attempts
```

### Blueprints

Blueprints build on the game's `Preset` system, which already knows how to copy an area, rotate it, mirror it and serialize it to a script. `BuildMenuBlueprintPreset` extends it with the list of materials needed to build the blueprint. The preview is drawn offscreen: the selected area is rendered into a frame buffer with the game's own renderer, scaled down to at most 400 pixels and stored as a Base64 PNG. Blueprints are saved into the player's save data through patches on the save and load methods of `PlayerMob`. Exporting one to a text file or to an item keeps its script and preview, so it can be imported again or traded. For items, the data is split into chunks inside the item.

### Materials and settlement storage

To place one unit, the mod first looks for the item itself in the player's inventory and the settlement's storage. If it is not there, it looks for a recipe for the item whose ingredients are available and crafts one unit. For the storage side, the client subscribes to the settlement at the build location. The server attaches slot listeners to its storages and sends snapshots (contents every 500 ms, the list of storages every 5 seconds), so the client can check materials without opening a single chest.

### Progression

A patch on `Container.streamRecipes` records which recipes the player has seen, by recipe hash. New hashes are uploaded to the server in debounced batches, saved with the player and synced back on login. The menu hides items with no unlocked recipe.

```java
@ModMethodPatch(
    target = Container.class,
    name = "streamRecipes",
    arguments = {Tech[].class}
)
public class BuildMenuRecipeDiscoveryPatch {

    @Advice.OnMethodExit
    static void onExit(@Advice.Return(readOnly = false) Stream<ContainerRecipe> result) {
        List<ContainerRecipe> materialized = result.collect(Collectors.toList());
        BuildMenuRecipeDiscoveryPatchLogic.apply(materialized);
        result = materialized.stream();
    }
}
```

Besides this hook, the mod only patches the save and load methods of `PlayerMob`, `MainGameFormManager` (hotkeys and HUD), `ServerClient.dispose` (per-player cleanup) and `Server.tick` (the sync managers).

## Installation

Subscribe on the [Steam Workshop page](https://steamcommunity.com/sharedfiles/filedetails/?id=3788439464) and Steam downloads the mod for you. Enable it in Necesse's mod list if it is not already enabled, then load your world.

**Multiplayer.** The mod has to be installed on the server as well as on the players' clients, because settlement storages are saved on the server. Players who do not want to use it can simply leave it enabled without using its functions.

**Controls.** The mod adds these to the game's controls menu, with these defaults:

| Action | Default key |
| --- | --- |
| Open Build Menu | G |
| Open Blueprints | H |
| Rotate | R |
| Mirror Horizontally | T |
| Mirror Vertically | Y |

**Configuration.** On first start the mod writes `config.txt` to the `mods/BuildMenu` folder inside the game's app data folder (on Windows, `C:\Users\<Username>\AppData\Roaming\Necesse\mods\BuildMenu`). It has one option, `skipProgression` (default `false`). Set it to `true` to skip the unlocked-recipe check and show every recipe as unlocked.

## Building from source

The build compiles against the game's own `Necesse.jar` and `lib` folder, so you need Necesse installed and a JDK. I build with JDK 12, while the code itself is compiled at Java 8 level. The Gradle wrapper is included, so no separate Gradle install is needed.

1. Set `gameDirectory` at the top of `build.gradle` to your Necesse install folder. The build stops with an error if it cannot find `Necesse.jar` there.
2. Point `JAVA_HOME` at your JDK and run the `buildModJar` task from the repository root. In PowerShell:

   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-12.0.2"
   .\gradlew.bat buildModJar
   ```

   The mod jar is written to `build/jar/Build Menu.jar`.
3. To test the built mod without being subscribed to it on Steam, and to publish or update it, add a launch option to Necesse in Steam that points at the build output:

   ```
   -mod G:\path\to\BuildMenu\build\jar
   ```

   When the game is started with that option, the in-game mod browser lets you upload the mod as a new Workshop item or update the existing one.

## Tech stack

- Java, compiled at source and target level 1.8
- Gradle build (wrapper included) that generates the mod info file and packages the mod jar
- Necesse modding API: custom game tools, forms and UI components, network packets, the `Preset` system, container and recipe APIs
- ByteBuddy method advice for the game hooks
- Mod ID `thealmightylootius.buildmenu`