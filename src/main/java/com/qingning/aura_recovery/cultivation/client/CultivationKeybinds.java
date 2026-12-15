package com.qingning.aura_recovery.cultivation.client;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;

public class CultivationKeybinds {
    public static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of(Aura_Recovery.MOD_ID, "cultivation"));
}
