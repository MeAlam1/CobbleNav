# Changelog

## 2.5.1

### Additions
- Added a Generation filter to the PokéFinder. Pick one or more generations to track every Pokémon introduced in them. Regional forms count as the generation of their species.
- Added the client option "Show Pokémon Instead of Squares on Radar" (off by default). When on, the PokéFinder radar shows Pokémon models instead of squares.

### Fixes
- Fixed a crash when opening the PokéFinder screen or picking a gender with a gender filter active.

### Developer
- Added the PokéFinder filter `generation`.

### Localization
- Added `gui.cobblenav.pokefinder.section.generation`, `gui.cobblenav.pokefinder.chip.generation`, `gui.cobblenav.pokefinder.hint.generation` and `gui.cobblenav.client_config.option.enable_pokemon_models_on_radar`. Only `en_us` is translated.
