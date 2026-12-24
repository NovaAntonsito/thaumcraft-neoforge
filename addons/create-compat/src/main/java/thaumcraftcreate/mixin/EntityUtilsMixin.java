package thaumcraftcreate.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraftcreate.EngineersGoggles;

/**
 * Engineer's goggles count as goggles of revealing. A mixin rather than a hook in Thaumcraft, so that the addon
 * works with any Thaumcraft that has these two methods, whichever branch it was built from.
 */
@Mixin(EntityUtils.class)
public abstract class EntityUtilsMixin {
    @Inject(method = {"hasGoggles", "hasRevealer"}, at = @At("HEAD"), cancellable = true)
    private static void thaumcraftcreate$engineersGoggles(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Player player && EngineersGoggles.wornBy(player)) cir.setReturnValue(true);
    }
}
