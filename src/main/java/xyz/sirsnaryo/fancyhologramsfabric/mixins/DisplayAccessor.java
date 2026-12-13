package xyz.sirsnaryo.fancyhologramsfabric.mixins;

import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Display.BillboardConstraints;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface DisplayAccessor {
    @Invoker("setTransformation")
    void fancyHolograms$setTransformation(Transformation transformation);

    @Invoker("setBillboardConstraints")
    void fancyHolograms$setBillboard(BillboardConstraints constraints);

    @Invoker("setViewRange")
    void fancyHolograms$setViewRange(float range);

    @Invoker("setBrightnessOverride")
    void fancyHolograms$setBrightness(net.minecraft.util.Brightness brightness);

    @Invoker("setGlowColorOverride")
    void fancyHolograms$setGlowColor(int color);

    @Invoker("setShadowRadius")
    void fancyHolograms$setShadowRadius(float radius);

    @Invoker("setShadowStrength")
    void fancyHolograms$setShadowStrength(float strength);
}
