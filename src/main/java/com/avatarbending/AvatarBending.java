package com.avatarbending;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(AvatarBending.MODID)
public class AvatarBending {
    public static final String MODID = "avatarbending";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AvatarBending() {
        LOGGER.info("Avatar Bending Arts loading");
    }
}
