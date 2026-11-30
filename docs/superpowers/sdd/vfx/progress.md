# SDD ledger: VFX engine upgrade

Branch `vfx-engine` from `dev` 71fb403 (cloud session, Linux, llvmpipe). Plan: `plan.md`.

## Resume point

Piece 1 (pure toolkit) in progress.

## Rulings

- Ruling V-1: Construct look travels through the VfxSpec seam (new `Mesh` part on the anchored
  sustained effect), not through new synced entity data. The construct renderer draws the meshes
  of the effect anchored to it. Cost if wrong: a viewer who starts tracking a construct mid-flight
  sees no body until the server re-sends its effect (same limitation the ember stream already has).

## Findings
