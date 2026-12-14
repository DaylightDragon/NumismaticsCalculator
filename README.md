# Numismatics Calculator

### ! Make sure to check the correct repository branch for your version! (1.20.1 / 1.21.1) !

# What This Does

This is a client-side forge mod that adds calculator functionality to coin items from the mod `"Create: Numismatics" by IThundxr`.  

This is useful because those coins have values like `1`, `8`, `16`, `64`, `512` and those are VERY hard to calculate for random sums like "75" if you have those coins as the main economy on an SMP and you trade everything for those.  

With the calculator you won't need to struggle with your system calculator, since this one is built into your game and has a lot of functionality specifically for this purpose.  

# Usage And Functionality

Video Showcase:

[![Video Showcase](images/videoShowcaseThumbnail.png)](https://www.youtube.com/watch?v=ALnLrNNucFA)

## Total Slot Value

![Total Slot Value](images/tooltip.png)

By holding down `SHIFT` (can be configured) you can see the total value of every single slot with a coin.  

Remember, that you can check if you have the right sum available to pay someone with the `Selection` feature from the `Summation Tab` in the `Main Overlay`.  

## Control Panel

When opening your inventory, you'll see the mod's **Control Panel**.  

![Control Panel](images/controlPanel.png)

It lets you toggle the visibility of the **Main Overlay** and open mod's settings  

Both actions are available as keybindings too:

![Keybindings](images/keybindings.png)

With those you can always toggle the `Main Overlay` with a key right from your inventory, even without the `Control Panel` visible.  

Additionally you can open the mod's `Config Screen` with a key too.  
  
The Main Overlay contains **two tabs** visible on the top:  

![Tabs](images/postitionAnimation.gif)
They even have a smooth position animation! (and it's configurable)

## Summation Tab

![Summation Tab](images/sumMode.png)

In the first tab you have a text displaying your total coins **in the inventory**, and coins in the selected area.  

You can toggle selection mode with the "Select button".  

It even **works in CHESTS** and all other containers:
![Summation Tab](images/chestSum.png)

## Conversion Tab

![Conversion Tab](images/conversionModeDefault.png)

In the second tab you can enter an amount of `¤` to actual coins. By default, it'll tell you a general coin composition as if you had infinite coins.

Since the original mod has a coin type for `1 ¤`, there is never expected any sum in return.  

And there is a second mode accessible with the `Only available` checkbox:

![Only available Mode](images/conversionModeAvailable.png)

This mode will only work with coins in your inventory and tell you if you don't have enough.

"Only Available" mode will take into account the cases when you **have to OVERPAY or you DON'T HAVE ENOUGH**:

![Overpaying](images/overpaing.png)

![Missing](images/missing.png)

## Mod Config Screen

![Mod Config Screen](images/config.png)

By pressing the second button in your `Control Panel` or just by pressing a configured keybind, you can open the mod's `Config Screen`. Here you can toggle features on and off.  

# Notes

Current known bugs:

- None! :D

Feel free to let me known if you encounter any.

# Supported Versions

- 1.20.1 - Forge, Fabric (and Quilt)  
- 1.21.1 - Fabric, NeoForge (**\*CHECK `architectury/1.21.1` BRANCH**) 

# Building From Source Code

*Read extra notes below too  

- Launch your installed [Intellij IDEA](https://www.jetbrains.com/idea/) (Community Edition will work just fine)  
- File -> New -> Project from Version Control -> paste `https://github.com/DaylightDragon/NumismaticsCalculator.git` in there, or just clone the repository in any other way  
- Select JDK 21 (read below\*), [Adoptium Temurin JDK](https://adoptium.net/temurin/releases?version=21&os=any&arch=any&mode=filter) recommended
- Let `Gradle` load/sync the project's configuration. Or manually start it by finding the `Gradle` icon (elephant) on the right and pressing "Sync all Gradle projects" (2 arrows)  
- Make sure the bar on the bottom right disappeared after loading everything  
- In `Gradle` tasks now use `forge / fabric -> Tasks -> loom -> runClient` and to run the game and `forge / fabric -> Tasks -> build -> build` to create a jar in `/(forge/fabric)/build/libs/<...>.jar`.

## Dev Runtime Dependencies (Create: Numismatics)

The mod has no compile-time dependency on Create or Create: Numismatics, but running `forge:runClient` / `fabric:runClient` without them means there are no coins to test with. On this 1.20.1 branch the companion mods are declared as Gradle `modRuntimeOnly` dependencies and resolved from Modrinth / Create's Maven repositories on the first sync. Loom downloads them, remaps them into the official Mojang mappings used by the dev runtime, and puts them on the dev classpath automatically — there are no jars to download or drop into `run/mods` manually.

### Forge 1.20.1

Configured in `forge/build.gradle`:

| Dependency | Version | Source |
|---|---|---|
| `Create` | 6.0.8 (`mc1.20.1-6.0.8`) | [Modrinth `create`](https://modrinth.com/mod/create) (project `LNytGWDc`) |
| `Create: Numismatics` | 1.1.0+forge-mc1.20.1 | [Modrinth `numismatics`](https://modrinth.com/mod/numismatics) (project `Jdbbtt0i`) |
| `Flywheel` | 1.0.5 (`flywheel-forge-1.20.1`) | [Create Maven](https://maven.createmod.net) |
| `Ponder` | 1.0.91 (`Ponder-Forge-1.20.1`) | [Create Maven](https://maven.createmod.net) |
| `Registrate` | MC1.20-1.3.3 | [Create mirror](https://maven.ithundxr.dev/mirror) |
| `MixinExtras` | 0.5.3 (`mixinextras-forge`) | Maven Central |

Notes:
- Loom strips Forge JarJar metadata from remapped classpath mods, so the jars embedded in Create (`Flywheel`, `Ponder`, `Registrate`) are declared explicitly at the same versions Create 6.0.8 bundles.
- `MixinExtras Forge` is a mapping-independent JarJar wrapper around MixinExtras core. It is kept as a raw jar and copied into `forge/run/mods` by the `forge:syncDevMods` task, which `forge:runClient` depends on, so Forge's JarJar loader can resolve its embedded core jar.
- These versions are the newest 1.20.1 pair compatible with each other: Numismatics 1.1.0 requires Create `[6.0.8,6.1.0)` and Forge `[47,)`.

### Fabric 1.20.1

Configured in `fabric/build.gradle` (Fabric uses official Mojang mappings on this branch):

| Dependency | Version | Source |
|---|---|---|
| `Create Fabric` | 6.0.8.1+build.1744-mc1.20.1 | [Modrinth `create-fabric`](https://modrinth.com/mod/create-fabric) (project `Xbc0uyRg`) |
| `Create: Numismatics` | 1.1.0+fabric-mc1.20.1 | [Modrinth `numismatics`](https://modrinth.com/mod/numismatics) (project `Jdbbtt0i`) |
| `MixinExtras` | 0.5.3 (`mixinextras-fabric`) | Maven Central |
| `Flywheel Fabric` / `Ponder Fabric` | 1.0.5-264 / 1.0.91 | [Create Maven](https://maven.createmod.net) |
| `Registrate Fabric` / `Milk Lib` / `Dripstone Fluid Lib` | 1.3.79-MC1.20.1 / 1.2.60 / 3.0.2 | [devOS Maven](https://mvn.devos.one) |
| `Porting Lib` modules | 2.3.13+1.20.1 (all modules in Create's bundle) | [devOS Maven](https://mvn.devos.one/releases) |
| `Forge Config API Port` | 8.0.0 | [Fuzs Maven](https://raw.githubusercontent.com/Fuzss/modresources/main/maven) |
| `Reach Entity Attributes` | 2.4.0 | [JamiesWhiteshirt Maven](https://maven.jamieswhiteshirt.com/libs-release) |
| `night-config` core/toml, `jsr305`, `javax.annotation-api` | 3.6.3 / 3.0.2 / 1.3.2 | Maven Central |

Notes:
- Fabric production jars are intermediary-mapped, so they cannot simply be placed into `run/mods` in a Mojang-mapped dev environment; Loom remaps them to the dev mappings automatically.
- Loom strips jar-in-jar metadata from remapped Fabric mods in dev, so every dependency embedded in Create Fabric 6.0.8.1 (including all Porting Lib modules, MixinExtras 0.5.3, etc.) is declared explicitly with `transitive = false` at the exact bundled versions. This also avoids pulling outdated transitive versions from upstream POMs.
- Fabric Loader only bundles MixinExtras 0.5.0, while Numismatics requires 0.5.3+, hence the explicit `mixinextras-fabric:0.5.3` dependency.

## Extra notes:

The 1.20.1 branch builds with **JDK 21** (JDK 17+ works) and targets **Java 17**.
