# Changelog

## 2.5.0

### Additions
- Added Old PokéNav loot to Ancient City chests (12.5% chance).
- Added a Pokémon picker to the PokéFinder: a searchable grid of Pokémon models. Click a Pokémon to track it.
- Added an "All / Nearby" switch to the PokéFinder picker. "Nearby" only shows Pokémon that can spawn where you stand or are already nearby.
- Added one-click PokéFinder traits: Shiny, Alpha, Uncaught, gender, type, EV yield, size, ability and spawn bucket.
- Added a Level filter to the PokéFinder. Pick Exact, Below, Above or Between, type the level and press Add or Enter. Each level you add shows in the Tracking bar.
- Added a "Tracking" bar to the PokéFinder that shows everything you track. Click an entry to stop tracking it.
- Added a live "Nearby matches" counter to the PokéFinder screen.
- Added a PokéFinder button to the PokéNav spawn details. It tracks that exact spawn (species, form and aspects) in the PokéFinder.
- Added the client option "PokéNav Button Replaces PokéFinder Filters". When on, the PokéNav button replaces all PokéFinder filters instead of adding one.
- Added a screen to place the PokéFinder overlay (client config, "Move PokéFinder Overlay"). Drag it anywhere, scroll to resize, use the arrow keys to nudge, and switch its shape.
- Added the client options "PokéFinder Overlay Position" (Auto or any screen corner) and "PokéFinder Overlay Shape" (Horizontal, Vertical or Compact).

### Changes
- Changed the PokéFinder screen to a completely new design in the PokéNav style. Typed filter fields are replaced by the picker and trait buttons. Filters saved by older versions still work and show in the Tracking bar.
- Changed the PokéFinder screen to use the PokéNav screen scale. Removed the separate PokéFinder screen scale option.
- Changed the Pokéfinder to only signal "Pokémon appeared" when at least one filter is active and you carry a Pokéfinder.
- Changed Pokéfinder signals so they no longer pile up (at most one waits per item).
- Changed the track button on the Location screen to use the server's search area size instead of a fixed 128 blocks.
- Changed the track button to ignore Pokémon owned by players.
- Changed the radial menu to enable Location, Map and Contacts based on what the server allows.
- Changed the PokéFinder overlay to a new design that matches the PokéFinder screen. It has a round radar with compass letters, distance rings and a facing arrow. A side panel shows your coordinates on one line and the nearest match with its distance in blocks.
- Changed PokéFinder radar dots: shiny Pokémon are pink, matches of your tracking are gold, and the nearest one is outlined. Pokémon outside the radar range stick to the edge.
- Changed the PokéFinder overlay to show the real installed mod version.
- Changed PokéFinder overlay scale and offset changes to apply right away instead of after a restart.

### Fixes
- Fixed a modified client being able to make the server load or generate chunks anywhere in the world.
- Fixed spam of spawn map and fishing map requests being able to lag the server.
- Fixed PokéNav and Fishingnav data being sent to players who don't carry the item.
- Fixed a server config with a syntax error being overwritten with defaults. The file is now left untouched and the error is logged.
- Fixed the Fishingnav auto-close on fish travel breaking with Cobblemon updates.
- Fixed revoked catalogue entries not updating on the client until relog.
- Fixed the PokéNav shaking when a catalogue entry is revoked.
- Fixed datapack changes to biome platforms needing a restart instead of applying on `/reload`.
- Fixed possible rendering glitches when reloading resource packs (F3+T).
- Fixed the Pokéfinder compass showing a blank or wrong frame after turning around or facing north-north-west.
- Fixed a client crash when opening the PokéNav on a server without spawn buckets.
- Fixed one broken species corrupting label and EV yield data for every species after it.
- Fixed settings files not being closed after loading and saving.
- Fixed spawn catalogue data holding on to the old player after a respawn.
- Fixed Pokéfinder overlay and spawn map performance.
- Fixed PokéFinder property filters with spaces, such as `ability=flame body` or `ability="flame body"`.
- Fixed an unknown ability in a PokéFinder property filter showing every Pokémon. It now matches nothing.
- Fixed PokéFinder overlay coordinates being 1 too high for negative values. They now match F3.

### Developer
- Added `RequestLimiter` to throttle expensive client requests.
- Added `ClientBridge` so common code can trigger client-only actions.
- Changed `OpenableItem.isOpened` to `CobblenavClient.isOpened(item)`.
- Changed `CobbleNav.VERSION` to `CobbleNav.version`, read from loader metadata.
- Changed catalogue sync to send only added and removed ids (`ClientSpawnDataCatalogue.removedIds`).
- Changed `PokenavOS` to also sync `canUseFishingAid`.
- Changed `LocationScreenInitDataPacket` to include the search area size.
- Changed `SpawnDataHelper.collect` and `BiomePlatforms.firstFitting` to take a lazy `Sequence`.
- Changed `PokefinderOverlay` and `TrackArrowOverlay` to no longer extend vanilla `Gui`.
- Removed `EditBoxMixin`.
- Added `RequestNearbySpeciesPacket` and `NearbySpeciesPacket`, and `SpawnDataHelper.nearbySpecies`. The packet maps each nearby species to its spawn buckets and lists all world buckets.
- Changed `PokefinderScreen` to extend `PokenavScreen`.
- Added PokéFinder filters `species`, `alpha`, `gender`, `elemental_type`, `ability`, `bucket` and `level`. Filters now describe themselves as removable chips (`RadarFilter.chips`).
- Changed `RadarFilterTypeRegistry` to map filter ids to classes. Removed `RadarFilterType` and its implementations, and the old filter row widgets and icons.
- Added `ConfigOption.ActionOption`, shown as a button in the config screen.
- Added `OverlayAnchor` and `OverlayLayout`, and `PokefinderOverlay.size` and `PokefinderOverlay.origin`.

### Localization
- Added keys for the new PokéFinder screen and overlay (`gui.cobblenav.pokefinder.*`), the overlay editor (`gui.cobblenav.overlay_editor.*`), the new client options and the PokéNav replace notification. Only `en_us` is translated.
- Removed the old PokéFinder filter keys (`gui.cobblenav.pokefinder.filter.*`, `gui.cobblenav.pokefinder.uncaught`) and `gui.cobblenav.client_config.option.pokefinder_screen_scale`.
