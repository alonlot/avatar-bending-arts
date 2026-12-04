package com.avatarbending.gametest.world;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a GameTest class or a single GameTest method that needs natural world generation (the real
 * chunk generator, biome source, structures or terrain heightmaps). Marked tests run only in
 * {@code ./gradlew runGameTestServerWorldgen} (normal terrain, fixed seed). All other tests run only
 * in {@code ./gradlew runGameTestServer} (a superflat world with no structures, caves or gravel).
 * See {@link GameTestWorldSplit}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface WorldgenGameTest {
    /** Why the test needs natural terrain. Required, so a reviewer can check the move. */
    String value();
}
