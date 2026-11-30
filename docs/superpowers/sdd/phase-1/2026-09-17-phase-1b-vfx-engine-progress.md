# SDD ledger — plan: docs/superpowers/plans/2026-09-17-phase-1b-vfx-engine.md

## Pre-flight conflict scan (2026-09-18)
BASE: 7c06f59 | branch: phase-1b-vfx-engine | Plan 1A merged to master.

Tasks: 1 VfxQuality config, 2 CurlNoise, 3 ColorRamp/FlameCurve, 4 python flame sprites,
5 particle engine, 6 ribbon meshes, 7 bloom/heat-haze post chain, 8 python mirror preview,
9 integration into FireFists.

### Cross-task rows
| Tasks | Produces -> Consumes | Finding |
|---|---|---|
| T1 -> T5,T6,T7,T9 | VfxQuality levels + Iris/Oculus detection | clean; pure class, JUnit-testable |
| T2 -> T5,T6,T8 | CurlNoise turbulence field | clean; pure |
| T3 -> T5,T8 | ColorRamp / FlameCurve | clean; pure |
| T4 -> T5 | flame sprite sheet + .mcmeta | clean; python asset gen |
| T5 -> T9 | custom particle type + provider | clean |
| T6 -> T9 | ribbon renderer | clean |
| T7 -> T9 | post chain | CONFLICT with T9 (see R22) |
| T8 -> (none) | mirror preview; mirrors T2/T3 maths | clean; drift risk noted in plan |
| T9 | rewrites FireFists.execute | CONFLICT (see R22) |

### Per-task self-consistency
T1-T4, T6, T8 internally consistent. T5 and T7 carry the API corrections I appended
(PostChain has no setUniform; quadSize declared on SingleQuadParticle). T9 is the problem row.

Ruling R22: Task 9 as written is a DEDICATED-SERVER CRASH and must not be implemented as
  drafted. The plan's rewritten FireFists.execute calls AvatarPostChain.markHeatSource(...) and
  VfxConfig.get() — both client-only — from a method that runs only on the server. This is
  already written into the plan as AMENDMENT 1, which every extracted task brief carries. The
  amendment is binding: Task 9 must instead build the VfxSpec seam the master spec calls for
  (an effect sink on AbilityContext that serialises to a packet server-side, with only the
  client handler touching renderer classes). Cost if wrong: Task 9 is the last task, so a wrong
  seam design is caught before anything downstream depends on it — but getting it right matters
  because Plan 1D copies the pattern across twelve abilities.

Ruling R23: Batching Tasks 1, 2 and 3 into ONE implementer dispatch. Why: all three are pure
  Java classes with no Minecraft imports, complete code and complete tests in the plan, mutually
  independent, same review surface — the same shape that worked for Tasks 2-4 and 5-6 in Plan
  1A. Cost if wrong: one combined diff is harder to bisect.
Tasks 1-3: implemented (commits 7c06f59..302c65b; unit tests 58 -> 76; GameTests 15 still pass).
  Implementer correctly split VfxQuality (pure, 0 Minecraft imports, unit-tested) from
  VfxConfig (Forge-aware: ForgeConfigSpec, ModList, Iris/Oculus detection) as instructed.
  CurlNoise, ColorRamp, FlameCurve all verified pure.
Tasks 1-3: review spec OK all three. Quality: 1 Critical, 1 Important, 2 Minor.
  CRITICAL: CurlNoise.sample() is NOT divergence-free, contradicting its own Javadoc and the
    entire reason the primitive exists. Each of the three potential channels is sampled with a
    DIFFERENT coordinate offset in its two derivative slots, so equality of mixed partials never
    applies. Reviewer verified numerically: divergence 1.8-3.6 at test points vs ~1e-3 for a
    correctly-channelled field. On screen this means particles converging or thinning instead of
    purely swirling. Defect originates in the task brief (agent-written), not the implementer.
  IMPORTANT: no test covers the divergence-free property — the 5 tests check determinism, seed
    variance, boundedness, continuity and finiteness. That gap is exactly why this shipped.
  Minors: VfxQuality is pure but lives in client/vfx/ rather than primitive/, weakening the
    directory-level signal; FlameCurve Javadoc calls a parabola a smoothstep.

Tasks 4-5: implemented (commits 302c65b..46c942a; 76 unit tests; 15 GameTests; client launches).
  Implementer found and fixed TWO real bugs on its own by booting the client and decompiling
  vanilla bytecode: (1) the particle json referenced avatarbending:particle/flame_sheet when the
  atlas-stitched id is avatarbending:flame_sheet — produced "Missing particle sprites" every
  boot; (2) the additive render type bound the raw source PNG and skipped RenderSystem.setShader,
  so atlas-relative UVs would have sampled the wrong pixels. Both confirmed against vanilla's own
  PARTICLE_SHEET_OPAQUE. Amendment 1 compliance verified: no server-side path into client classes.

Ruling R24: Fix CurlNoise immediately, before reviewing Tasks 4-5, because Task 5's particle
  motion already consumes it and the fix is API-compatible (same signature, corrected internals)
  so it propagates for free. Why this is not a deferrable Minor: divergence-free motion is the
  single property that distinguishes curl noise from ordinary noise, and this project's headline
  requirement is that fire must not look like vanilla fire. Cost if wrong: a contained change to
  one pure class plus one new numerical test.
Tasks 1-3: fix round 1/5 (CurlNoise Critical + 2 minors ADDRESSED; commits 46c942a..116cb33;
  unit tests 76 -> 77). Divergence at the worst point dropped 3.05 -> 0.27 with tolerance 0.5.
  Implementer PROVED discrimination: reverting to the old formula makes divergenceIsNearZero
  fail with "was 3.0521..., expected magnitude under 0.5", then restored. VfxQuality moved to
  primitive/ alongside the other pure classes.
Tasks 1-3: complete (commits 7c06f59..116cb33, review clean)
Tasks 4-5: review spec OK except 2 checklist items. Quality: 0 Critical, 2 Important, 1 Minor.
  Both self-reported bug fixes INDEPENDENTLY VERIFIED correct (atlas id; shader+atlas binding).
  Sprite sheet verified genuinely soft: 194 distinct alpha levels in frame 0, mcmeta frame count
  matches the PNG. Additive blend and depth-write-off confirmed from actual GL calls.
  IMPORTANT 1: VfxQuality is listed as consumed by the Task 5 brief but is referenced NOWHERE.
    grep finds zero call sites for scaleParticles in the whole codebase. Low/Medium currently do
    nothing to cheapen particles. Legitimate as deferred-to-Task-9 (there is no spawn path yet)
    but must not be silently lost.
  IMPORTANT 2: back-to-front sorting unmet, AND the stated justification is factually wrong. The
    reviewer decompiled ParticleEngine from the real mapped jar: `particles` is
    Map<ParticleRenderType, Queue<Particle>> — a plain FIFO, no distance comparator. Forge's
    comparator orders BUCKETS, not particles within one. Harmless here because additive blending
    is order-independent, but the false claim is now written into our codebase and would mislead
    any future non-additive particle type.
  Minor: FlameParticleOptions is common-side but sits under client.vfx, working against the
    "nothing under client reaches the server" mental model.

Tasks 6-7: implemented (commits 116cb33..a84cdb4; unit tests 77 -> 83; GameTests 15; client
  launches at both high and low quality). Implementer decompiled Forge 47.4.23 before trusting
  the briefs and found THREE more brief bugs: RenderStateShard constants are protected;
  PostChain.passes needs reflection (my own API correction said a plain loop would do — it does
  not); the post-chain JSON read and wrote minecraft:main in one pass, fixed to vanilla's
  swap+blit pattern, and its texCoord formula assumed NDC instead of pixel-space vertices.
  Honest caveat recorded: AvatarPostChain only compiles its GLSL on RenderLevelStageEvent
  .AFTER_LEVEL, which never fires at the main menu — so boot proves init safety, NOT that the
  shader compiles in a loaded world. Cannot close that without GUI control.

Ruling R25: Carry both Tasks 4-5 Importants into Task 9's dispatch rather than opening a
  separate fix round. Why: Task 9 IS the spawn path, so quality scaling has no earlier home, and
  the sorting item is a one-line comment correction in code Task 9 already rewrites. Cost if
  wrong: if Task 9 misses them they surface again at the final whole-branch review, which is the
  backstop by design.
Tasks 8-9: implemented (commits a84cdb4..4cadc53; unit tests 83 -> 86; GameTests 15; client OK).
  PLAN 1B ALL 9 TASKS IMPLEMENTED.
  Task 9 correctly REJECTED the brief's draft (dedicated-server crash) and built the VfxSpec
  seam: AbilityContext.vfx() -> VfxSpec.FlameTrail (ability package, only Vec3, no GL types) ->
  ServerVfxEmitter -> one SPlayVfxPacket pinned PLAY_TO_CLIENT -> ClientVfxHandler, the only
  class touching VfxConfig/FlameParticleOptions/RibbonRenderer/AvatarPostChain. Verified by grep
  that nothing under ability/ imports com.avatarbending.client.
  Finding A RESOLVED: VfxQuality.scaleParticles now actually called from the client spawn path.
  Finding B RESOLVED: corrective paragraph added to AvatarParticleRenderTypes after the
  implementer independently decompiled ParticleEngine and confirmed the FIFO queue.
  Implementer found a real bug: PacketDistributor.TRACKING_ENTITY_AND_SELF writes directly to
  ServerPlayer.connection, which is null for the detached GameTest players — guarded in
  ServerVfxEmitter (also correct for real disconnect races) rather than weakening the tests.
  NOT DONE, correctly flagged: Amendment 2 (public/private sync split for remote-player tinting).
  It was not required for Fire Fists and is carried forward.
Tasks 6-9: review (opus) — architecture SOUND, rendering layer NOT READY. 2 Critical, 6
  Important, 10 Minor. Reviewer disassembled the real mapped jar and read Forge's own patch set.
  C-1 CRITICAL: shaders/program/heat_haze.json names its GLSL WITHOUT a namespace
    ("vertex": "heat_haze"). Forge's patched EffectInstance does ResourceLocation.tryParse(name),
    so it resolves to minecraft:heat_haze and asks for assets/minecraft/shaders/program/... which
    does not exist. PostChain construction throws IOException, AvatarPostChain catches it, sets
    loadFailed, logs ONE warn — and Layer 3 of the VFX engine is permanently, SILENTLY off. The
    whole bloom/heat-haze feature has never run. Fix: "avatarbending:heat_haze".
  C-2 CRITICAL: AvatarPostChain never rebinds the main render target after chain.process().
    PostPass.process ends with unbindWrite() which binds GL framebuffer 0. AFTER_LEVEL dispatches
    immediately before vanilla clears depth and draws the first-person hand — so at High/Ultra
    the held item/arm would draw into the default framebuffer and vanish.
  I-1: ribbon age is incremented in a RENDER event, so RIBBON_LIFE_TICKS=8 means 8 FRAMES —
    133ms at 60fps, 55ms at 144Hz. Framerate-dependent flicker, and lifeFraction mixes a
    sub-tick partialTick into a frame counter.
  I-2: the ribbon is built as a HORIZONTAL band (both edges keep center[1]). Fire Fists' spline
    runs along the look vector from the eye, so at level pitch the camera sits IN that plane and
    the band projects to a ~1px line; looking straight up or down gives dx==dz==0 so left==right
    and the ribbon has literally ZERO WIDTH. This is the layer the master spec calls "the single
    largest contributor to looking like the show" and it is effectively invisible to the caster.
  I-4: SSpawnRibbonPacket is dead code, still registered, and its decoder does
    readVarInt() then new ArrayList<>(count) — a hostile server sends Integer.MAX_VALUE and the
    client allocates a 2-billion-element array before validating a byte.
  I-5: the connection==null guard is harmless but rests on two wrong premises (ChunkMap already
    null-guards TrackedEntity; vanilla never nulls ServerPlayer.connection).
  I-6: ClientVfxHandler imports FireFists for a rendering constant, inverting the seam.
  M-10 (honest ceiling note): heat_haze.fsh has no blur — it is a local contrast boost, not a
    glow; the haze is full-screen; the ribbon is untextured flat colour. All match the briefs, so
    not spec failures, but none will deliver "looks like the show" alone.
  SOUND and signed off: the VfxSpec seam is airtight (grep-verified, dedicated server survives a
    cast), all 5 packets pinned, gameplay byte-identical, quality scaling genuinely live
    (trail LOW 2 / ULTRA 11; segments LOW 6 / ULTRA 36), both self-reported shader fixes verified
    byte-for-byte against vanilla's creeper.json and blit.vsh, ribbon strip genuinely continuous.

Ruling R26: Fix C-1, C-2, I-1, I-2 and I-4 before Plan 1B is called done. Why: C-1 means the
  entire third VFX layer has never executed and fails silently, which is precisely the failure
  mode that would leave the user saying "it looks flat" with no diagnosable cause; C-2 corrupts
  the frame; I-2 makes the ribbon invisible from the only viewpoint that matters; I-1 makes its
  lifetime depend on framerate; I-4 is a remote allocation DoS in dead code. The remaining
  Importants and Minors are deferred to the phase's final review. Cost if wrong: one focused fix
  round on rendering code that no test currently covers.
Tasks 6-9: fix round 1/5 (C-1, C-2, I-1, I-2, I-4 all fixed; commits 4cadc53..ae2848c;
  unit tests 86 -> 90 incl. new RibbonMathTest; GameTests 15).
  BIGGEST UNVERIFIED RISK IN THE PROJECT NOW CLOSED: the implementer built a temporary
  env-var-gated debug hook that force-constructs the PostChain one client tick after startup,
  with no level required, and logged
  "[PostChain self-test] SUCCESS: avatar_bloom_haze loaded and heat_haze.vsh/.fsh compiled
  without error." The hook was removed before committing and is not in the diff. This proves the
  GLSL genuinely compiles, which no main-menu boot could establish.
  I-2 fixed with a new pure primitive/RibbonMath (camera-facing perpendicular) with unit tests —
  the right call, since it keeps the geometry testable without a game.
Tasks 6-9: fix round 2/5 — RibbonMath test discrimination (commit 7d1d1c8). Implementer
  temporarily restored the old horizontal-band formula and confirmed ALL FOUR tests then fail,
  with real messages ("must lean toward the camera's Y offset ==> expected: <-0.928> but was:
  <0.0>"), then reverted byte-identically. Third time this project has caught a test that could
  not fail; now it can.
Tasks 6-9: complete. PLAN 1B ALL 9 TASKS COMPLETE — 90 unit tests, 15 GameTests.

## FINAL WHOLE-BRANCH REVIEW (opus) — Plan 1B. Verdict: DO NOT MERGE AS-IS.
Structurally sound (seam real, quality slider live, all 7 prior findings stayed fixed, Layers 1
and 2 visible to a player) but Layer 3 does not ship, plus one GL leak into vanilla.

C1 CRITICAL — the deepest bug found in this project. AvatarPostChain reflects
  PostChain.class.getDeclaredField("passes"). Its own javadoc argues mapping_channel=official
  makes dev and production field names identical. THAT IS WRONG: official names the DEV
  environment only; production runs SRG and reobfJar rewrites bytecode but NEVER string literals
  passed to reflection. I verified independently: build/createMcpToSrg/output.tsrg:44706 reads
  `passes f_110009_`, and build.gradle:433 is `finalizedBy 'reobfJar'`. So in any shipped jar the
  field never resolves, setUniform returns early, HazeStrength stays at its json default of 0.0,
  and heat_haze.fsh reduces to an exact copy of the frame — while still allocating the swap
  target and running two fullscreen passes per frame. Layer 3 is INERT FOR EVERY REAL USER, and
  the dev-only self-test hook that proved the GLSL compiles could never have caught it.
C2 CRITICAL — AvatarParticleRenderTypes.FLAME_ADDITIVE.end() disables blend but never restores
  defaultBlendFunc(), so the additive blend FUNCTION leaks. Verified against the mapped jar that
  neither ParticleEngine.render nor LevelRenderer.renderSnowAndRain repairs it, so while any
  ember is alive during rain or snow vanilla weather renders additively. Our own RIBBON_ADDITIVE
  does restore it — the two are inconsistent.
I1 haze decay is per-frame (same bug class as the already-fixed ribbon aging). I3 post chain has
  no work-avoidance. I5 the flame trail overshoots entity targets and terminates on the wall 18
  blocks behind — the most player-visible defect of the lot. I4 FlameParticleOptions r/g/b are
  transmitted then discarded, so the plan's water/air reuse story and blue-flame-at-Master do not
  work. I7 all ribbons share one TRIANGLE_STRIP batch, saved from visible bridging polygons only
  by alpha reaching ~0 at both ends. I8 two client.* classes load on a dedicated server, safe
  only by coincidence of imports.

R1 (readiness, most valuable): SPlayVfxPacket is ANONYMOUS — no caster entity id, no ability id.
  So effects freeze at a 50-100ms-stale server position, 1C literally cannot use this packet to
  trigger a remote player's animation, and nothing can be addressed after the fact. Cheap now,
  expensive after 1D copies the pattern twelve times.
R2 effects are fire-and-forget with no handle — 1D's sustained Fire Breathing and 1C's
  windup/release/recover beats both need start/update/stop.
R6 emission origin is the eye, not the hand — 1C animates a punch, so without R1's caster id the
  animation and the VFX will visibly disagree about where fire comes from.
R7 nothing tests the seam. A ~20-line JUnit scan of compiled classes would pin the exact
  invariant 1D is most likely to break.

Ruling R27: Final fix wave = C1, C2, I1, I3, I5, plus R1 and R7. Why these and not the rest:
  C1 and C2 are the reviewer's stated minimum to merge; I1/I3/I5 are a few lines each and I5 is
  the most visible defect a player would hit; R1 must land BEFORE Plan 1C because 1C's animation
  triggering depends on knowing who cast, and before 1D because twelve abilities will copy the
  packet shape; R7 is ~20 lines that permanently guard the Amendment 1 boundary that has already
  been violated once by a plan draft. I4, I7, I8, R2, R3 and the twelve Minors are deferred into
  the Plan 1C/1D plan documents rather than fixed here. Cost if wrong: a larger final round on a
  branch that is otherwise ready.
