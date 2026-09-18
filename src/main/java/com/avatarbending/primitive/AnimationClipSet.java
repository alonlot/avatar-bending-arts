package com.avatarbending.primitive;

/**
 * One ability's four animation clips, named by the master spec 5.2 primitive:
 * {@code ability -> { windup, loop, release, modifier }}.
 * Clip names are this mod's own animation ids (e.g. {@code "avatarbending:fire_fists_windup"}),
 * resolved to a loaded {@code KeyframeAnimation} only in {@code client/anim}, which is the one
 * place allowed to import playerAnimator.
 *
 * @param windup   required: the charge-up pose.
 * @param loop     optional: held while charge continues past the windup's length. Null if the
 *                 ability has no charge-hold stance (a tap-only ability).
 * @param release  required: the strike itself, whose tail keyframes ARE the recovery.
 * @param modifier optional: the R-click variant's clip. Null until the ability has one.
 * Blank optional slots ({@code loop}, {@code modifier}) are normalised to null, so "no clip" has
 * exactly one representation.
 */
public record AnimationClipSet(String windup, String loop, String release, String modifier) {
    public AnimationClipSet {
        if (windup == null || windup.isBlank()) throw new IllegalArgumentException("windup clip is required");
        if (release == null || release.isBlank()) throw new IllegalArgumentException("release clip is required");
        if (loop != null && loop.isBlank()) loop = null;
        if (modifier != null && modifier.isBlank()) modifier = null;
    }
}
