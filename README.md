# Avatar: Bending Arts test builds

For Minecraft 1.20.1 with Forge 1.20.1 (47.x). Also put **GeckoLib for Forge 1.20.1, version 4.8 or newer** in the
`mods` folder. Player Animator is already inside the jar.

Put only ONE of these jars in `mods`:

| File | What it is |
|---|---|
| `avatarbending-0.1.0-DEV-c9522838.jar` | The `dev` branch: merged and fully tested. |
| `avatarbending-0.1.0-PLAYTEST-5be81b54.jar` | The `playtest` branch: dev plus the unfinished show-accuracy fixes. Work in progress. |

The first builds (DEV-909a3766, PLAYTEST-ca85dfb2) crashed a real client with `NoSuchFieldError` because the
distributed jar was not reobfuscated. They are removed. These builds are reobfuscated. The PLAYTEST jar was started
on a real Forge 1.20.1-47.4.28 dedicated server with GeckoLib 4.8.4 without errors.

To download: click the jar name, then click the download button (arrow) at the top right of the file view.
