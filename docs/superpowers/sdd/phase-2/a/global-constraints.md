## Global Constraints

- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**. Never change versions. mod_id `avatarbending`, package `com.avatarbending`.
- **Memory lock — never skip.** Every Gradle command in this plan is run from the worktree root `C:\Users\alonl\avatar_wt\phase-2-water` exactly as written: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew <args> --console=plain`. Waiting for the lock is normal; never kill or bypass it.
- **No GUI, ever.** In-game verification = GameTests via `runGameTestServer`, plus `run/logs/latest.log` inspection. Never request desktop control.
- **Purity.** The classes this plan marks *pure* import nothing from `net.minecraft.*` / `net.minecraftforge.*` (they may import `com.avatarbending.core.MasteryTier`, which is itself pure). `WaterPurityTest` (Task 7) enforces it on compiled bytes; `ClientBoundaryTest` must keep passing.
- **Server authority.** Nothing here runs on the client. Every event handler returns early on the logical client.
- **World edits** (for Plan D, which consumes `WaterEditRules`): snapshot → set → post Forge place/break event with the player as actor → `snapshot.restore(true, false)` on veto; real hit face; per-cast caps (`WaterConfig.MAX_WATER_EDITS_PER_CAST`); never touch a block entity; never drop items; seed positions with `hit.getBlockPos().relative(hit.getDirection())`. Plan A performs no block edits itself.
- **Packets:** Plan A adds none. (Rule for any later change: 6-arg `registerMessage` with explicit `NetworkDirection`, bounded decoders.)
- **Namespaced resource ids** (`avatarbending:...`) in every JSON and every `ResourceLocation` string. No reflection in this plan (SRG rule therefore not exercised).
- **Merge safety:** all registrations live in `registry/Water*` classes; shared files (`AvatarBending.java`, `en_us.json`) get append-only hooks — exactly two lines in `AvatarBending`'s constructor, and new `en_us.json` keys inserted just before the closing `}`.
- **Tests that can fail:** every task that guards key behaviour has a "temporarily break X, confirm RED, restore" step. Do it and report it.
- **Git:** never commit `build/`, `.gradle/`, `run/`, `.superpowers/`. `git add` the exact paths listed. Commit trailer on every commit: `Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>`. If git complains about identity: `git -c user.email=david.bolotnikoff@gmail.com -c user.name=alonl commit ...`.
- **No invented content.** Canon names (Tui and La, lunar attunement, healer's touch, Mako vs Ming-Hua conductivity) go in Javadoc; gameplay deviations are labelled D1-D12.

---

