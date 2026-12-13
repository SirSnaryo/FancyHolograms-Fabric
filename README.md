# FancyHolograms (Fabric)

A Fabric mod inspired by FancyHolograms. It creates text, item, and block holograms with vanilla display entities for Minecraft singleplayer and LAN worlds. Version 1.0.0; authors SirSnaryo and Oliver.

## Links

- **Source:** [GitHub](https://github.com/SirSnaryo/FancyHolograms-Fabric-)
- **Report issues:** [GitHub Issues](https://github.com/SirSnaryo/FancyHolograms-Fabric-/issues)
- **Documentation:** [FancyHolograms docs](https://fancyinnovations.com/docs/minecraft-plugins/fancyholograms)
- **Command reference:** [Hologram commands](https://fancyinnovations.com/docs/minecraft-plugins/fancyholograms/commands/hologram)
- **Developer API:** [API guide](https://fancyinnovations.com/docs/minecraft-plugins/fancyholograms/api/getting-started)
- **Discord:** [FancyInnovations community](https://discord.gg/ZUgYCEJUEx)
- **Buy Me a Coffee:** [Support upstream author Oliver](https://www.buymeacoffee.com/realoliver)

## Compatibility

- Minecraft 26.4 (default build target)
- Minecraft 26.3, 26.2, 26.1.2, 26.1.1, and 26.1
- Fabric Loader 0.20.1 or newer
- Java 25 or newer
- Fabric API matching the selected Minecraft version

Open a singleplayer world to LAN normally. Holograms use vanilla display entities and are sent to joining players; players joining a LAN world do not need this mod installed to see those entities.

## Build

Use JDK 25 or newer. Run `./gradlew build` for Minecraft 26.4. To build a different supported version, use `./gradlew build -Pminecraft_version=26.3` (or `26.2`, `26.1.2`, `26.1.1`, or `26.1`). The build selects its matching Fabric API and command source set.

## Commands

- `/hologram create <text|item|block> <name>`
- `/hologram list`, `/hologram nearby <range>`, `/hologram info <name>`
- `/hologram copy <source> <newName>`
- `/hologram remove <name>`
- `/hologram backup <name>` and `/hologram restoreBackup <name>`
- `/hologram convertNearby <range>` to tag nearby vanilla display entities
- `/hologram edit <name> addLine <text>`
- `/hologram edit <name> setLine <line> <text>`
- `/hologram edit <name> insertBefore|insertAfter <line> <text>`
- `/hologram edit <name> removeLine <line>`
- `/hologram edit <name> page list|add|remove|set|next|previous|auto`
- `/hologram edit <name> moveHere|moveTo <x> <y> <z>`
- `/hologram edit <name> scale <factor>`
- `/hologram edit <name> rotate <degrees>` and `rotatepitch <degrees>`
- `/hologram edit <name> billboard <fixed|center|horizontal|vertical>`
- `/hologram edit <name> textAlignment <center|left|right>`
- `/hologram edit <name> textShadow <true|false>` and `seeThrough <true|false>`
- `/hologram edit <name> shadowRadius <value>` and `shadowStrength <value>`
- `/hologram edit <name> background <#RRGGBB|#AARRGGBB|transparent>`
- `/hologram edit <name> textOpacity <0-255>`
- `/hologram edit <name> visibilityDistance <range>`
- `/hologram edit <name> brightness <block 0-15> <sky 0-15>`
- `/hologram edit <name> glowing <true|false>` and `glowColor <color>`
- `/hologram edit <name> item` (hold an item first)
- `/hologram edit <name> block <block-state>`
- `/hologram edit <name> fileContent <relative-path>`
- `/hologram edit <name> interact <left|right> <message|playerCommand|consoleCommand|nextPage|previousPage|none> [value]`
- `/hologram edit <name> linkWithNpc <entity-name-or-UUID>` and `unlinkWithNpc`

Text supports a MiniMessage-style subset of colors, hex colors, and style tags such as `<bold>` and `<italic>`. File content is read from the save's `FancyHolograms` folder; files are limited to 1 MB.

Pages and interactions are global for the hologram. Per-player page state is not included. The `linkWithNpc` command links a hologram to a loaded vanilla entity; it is not a FancyNpcs plugin integration.

## Scope and limitations

This is a community Fabric adaptation, not the Paper/Folia FancyHolograms plugin. It uses Minecraft display entities. PlaceholderAPI, MiniPlaceholders, direct FancyNpcs plugin hooks, and other Paper-only integrations are not included. The mod has not been runtime-tested across every supported Minecraft version, and it does not claim full upstream feature parity.

## Source and license

The MIT license and upstream attribution are included in the project. The published Modrinth version includes a source JAR. The implementation is based on the FancyHolograms project by FancyInnovations; see `LICENSE` for copyright and license terms.
