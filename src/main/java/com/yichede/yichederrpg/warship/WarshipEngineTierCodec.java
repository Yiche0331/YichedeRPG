package com.yichede.yichederrpg.warship;

import com.mojang.serialization.Codec;

final class WarshipEngineTierCodec {
    static final Codec<WarshipEngineTier> CODEC = Codec.STRING.xmap(
            name -> WarshipEngineTier.valueOf(name.toUpperCase(java.util.Locale.ROOT)),
            tier -> tier.name().toLowerCase(java.util.Locale.ROOT));

    private WarshipEngineTierCodec() {
    }
}
