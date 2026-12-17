package com.soulscombat;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config: saves/&lt;world&gt;/serverconfig/soulscombat-server.toml */
public final class CombatConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue FRIENDLY_FIRE;

    static {
        var builder = new ModConfigSpec.Builder();
        FRIENDLY_FIRE = builder
                .comment("Allow combat attacks to hit teammates and your own pets")
                .define("friendlyFire", false);
        SPEC = builder.build();
    }

    private CombatConfig() {}
}
