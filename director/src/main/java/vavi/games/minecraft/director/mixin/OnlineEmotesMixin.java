/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.director.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


/** emotes come from the local server, no need to sign in to Emotecraft's online service */
@Pseudo
@Mixin(targets = "io.github.kosmx.emotes.arch.online.OnlineNetworkInstance", remap = false)
abstract class OnlineEmotesMixin {

    @Inject(method = {"connect", "attempt"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void director$stayLocal(CallbackInfo ci) {
        ci.cancel();
    }
}
