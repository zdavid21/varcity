package hack.skate.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MinecraftClient.class)
public interface MinecraftClientAccessor {
    @Accessor
    Mouse getMouse();

    @Invoker("doItemUse")
    void execItemUse();

    @Invoker("doAttack")
    boolean execAttack();

    @Accessor(value="itemUseCooldown")
    void adjustCooldown(int var1);
}
