package com.avatarbending.client.creatures;

import com.avatarbending.client.creatures.model.LionTurtleAnimations;
import com.avatarbending.client.creatures.model.LionTurtleModelGeometry;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The generated Lion Turtle model has every part the creature is recognised by, and its texture matches. */
class LionTurtleModelTest {
    @Test
    void hasShellTreesLionHeadManeLegsAndTail() {
        List<String> bones = List.of(LionTurtleModelGeometry.BONES);
        for (String part : List.of("body", "trees_a", "trees_b", "neck", "head", "jaw", "mane", "mane_out", "tail",
                "leg_front_left", "leg_front_right", "leg_back_left", "leg_back_right",
                "leg_front_left_foot", "leg_front_right_foot")) {
            assertTrue(bones.contains(part), "missing part " + part);
        }
        assertEquals(bones.size(), bones.stream().distinct().count(), "duplicate part names");
    }

    @Test
    void idleAnimationIsSlowAndLooping() {
        assertTrue(LionTurtleAnimations.IDLE.looping());
        assertTrue(LionTurtleAnimations.IDLE.lengthInSeconds() >= 4f, "the idle is meant to be slow");
        assertTrue(LionTurtleAnimations.IDLE.boneAnimations().containsKey("head"));
        assertTrue(LionTurtleAnimations.IDLE.boneAnimations().containsKey("mane"));
    }

    @Test
    void textureMatchesGeometry() throws Exception {
        var img = ImageIO.read(Path.of("src/main/resources/assets/avatarbending/textures/entity/creatures/lion_turtle.png").toFile());
        assertEquals(LionTurtleModelGeometry.TEXTURE_WIDTH, img.getWidth());
        assertEquals(LionTurtleModelGeometry.TEXTURE_HEIGHT, img.getHeight());
    }
}
