/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.director.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vavi.games.minecraft.director.Job;


/** bots are offline players without a skin on mojang's server, take it from the resource pack */
@Mixin(PlayerInfo.class)
abstract class PlayerInfoMixin {

    @Shadow @Final private GameProfile profile;

    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void director$localSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        Job.Skin skin = Job.get().skins().get(profile.name());
        if (skin != null) {
            cir.setReturnValue(PlayerSkin.insecure(
                    new ClientAsset.ResourceTexture(Identifier.parse(skin.texture())), null, null,
                    "slim".equals(skin.model()) ? PlayerModelType.SLIM : PlayerModelType.WIDE));
        }
    }
}
