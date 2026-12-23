package thaumcraft.common.lib.potions;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.common.registry.TCMobEffects;

/**
 * Held by a tainted host: the victim cannot walk or jump, nor be knocked away, but can still fight. From the second level on it is also on
 * the floor. The holder renews it a few ticks at a time, so it ends by itself if the holder dies.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public class PotionTaintHold extends MobEffect {
    public PotionTaintHold() {
        super(MobEffectCategory.HARMFUL, 0x7A2A9A);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Thaumcraft.id("effect.taint_hold"), -0.95, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, Thaumcraft.id("effect.taint_hold"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, Thaumcraft.id("effect.taint_hold"), 1.0, AttributeModifier.Operation.ADD_VALUE);
    }

    /** Both sides: the client decides the pose of its own player, and the server the one the others see. */
    @SubscribeEvent
    static void playerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        var hold = player.getEffect(TCMobEffects.TAINT_HOLD);
        boolean down = hold != null && hold.getAmplifier() > 0;
        if (down && player.getForcedPose() == null) {
            player.setForcedPose(Pose.SWIMMING);
        } else if (!down && player.getForcedPose() == Pose.SWIMMING) {
            player.setForcedPose(null);
        }
    }
}
