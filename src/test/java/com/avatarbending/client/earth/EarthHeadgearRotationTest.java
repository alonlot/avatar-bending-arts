package com.avatarbending.client.earth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

/** The optional per-box rotation/pivot of the sculpted box parser (plain boxes stay unchanged). */
class EarthHeadgearRotationTest {
    private static ModelPart root(String boxesJson) {
        JsonArray boxes = JsonParser.parseString(boxesJson).getAsJsonArray();
        return EarthHeadgear.definition(new EarthHeadgear.Style(boxes, 64, 64)).bakeRoot();
    }

    @Test
    void rotatedBoxBecomesAChildPartPosedAtItsPivot() {
        ModelPart head = root("[{\"name\":\"flap\",\"uv\":[0,0],\"origin\":[-6,-4,-3],\"size\":[1,4,6],\"inflate\":0,"
                + "\"rotation\":[0,0,20],\"pivot\":[-5,-4,0]}]").getChild("head");
        ModelPart child = head.getChild("flap_r0");
        assertEquals(-5f, child.x, 1e-5);
        assertEquals(-4f, child.y, 1e-5);
        assertEquals(Math.toRadians(20), child.zRot, 1e-5);
        assertEquals(0f, child.xRot, 1e-6);
        assertEquals(0f, child.yRot, 1e-6);
    }

    @Test
    void boxWithoutRotationStaysOnThePartAndAddsNoChild() {
        ModelPart head = root("[{\"name\":\"plain\",\"uv\":[0,0],\"origin\":[-4,-8,-4],\"size\":[8,8,8],\"inflate\":0.5}]")
                .getChild("head");
        assertTrue(head.hasChild("plain_r0") == false);
        assertEquals(0f, head.zRot, 1e-6);
    }

    @Test
    void rotationOnABodyBoxWorks() {
        ModelPart body = root("[{\"part\":\"body\",\"name\":\"cowl\",\"uv\":[0,0],\"origin\":[-5,-1,-3],\"size\":[10,2,6],"
                + "\"inflate\":0,\"rotation\":[10,0,0],\"pivot\":[0,0,0]}]").getChild("body");
        assertEquals(Math.toRadians(10), body.getChild("cowl_r0").xRot, 1e-5);
    }
}
