# Hex Casting: Legacy

Hex Casting: Legacy is a Forge port of Hex Casting for Minecraft 1.12.2. It
preserves the `hexcasting` mod ID while adapting the mod's casting system,
items, blocks, effects, documentation, and integrations to the 1.12.2
environment.

This project is based on the upstream [Hex Casting](https://github.com/FallingColors/HexMod)
project and is maintained as a legacy branch for 1.12.2.

## Requirements

### Required mods

- Minecraft 1.12.2
- Minecraft Forge
- [Farmer's Future Delight](https://www.curseforge.com/minecraft/mc-mods/farmers-future-delight) 1.7.0 or later

Farmer's Future Delight supplies the Allay, the amethyst blocks and items, and
the cherry, mangrove, crimson, warped, and bamboo planks used in staff recipes.
Keep the corresponding features enabled in its configuration to use these recipes.

### Optional integrations

The following mods are supported as optional integrations. They are not
required to launch Hex Casting: Legacy unless a specific integration is being
used:

- [Patchouli](https://www.curseforge.com/minecraft/mc-mods/patchouli) (in-game guide)
- MixinBooter (Mixin-based integration features, including virtual Elytra)
- [Just Enough Items](https://www.curseforge.com/minecraft/mc-mods/jei)
- Baubles or [BaublesEX](https://www.curseforge.com/minecraft/mc-mods/baubles-ex) (install one)

Optional integrations are only active when their corresponding mod is
installed.

## Project status

This is an active 1.12.2 port. Some behavior is adapted from the modern
upstream implementation because Minecraft, Forge, rendering, data, and
dependency APIs differ between versions.

## Contributing

Bug reports and focused pull requests are welcome. When reporting a problem,
include the Minecraft version, Forge version, installed integration mods, and
the relevant `latest.log` excerpt when available.

Please keep changes scoped to the 1.12.2 port and preserve the `hexcasting`
mod ID for compatibility.

## Credits

Thanks to the Hex Casting development team and the authors of the compatible
dependencies and integration mods.
