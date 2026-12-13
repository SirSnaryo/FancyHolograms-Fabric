package xyz.sirsnaryo.fancyhologramsfabric.mixins;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display.TextDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(TextDisplay.class)
public interface TextDisplayAccessor {
    @Invoker("setText")
    void fancyHolograms$setText(Component text);

    @Invoker("getText")
    Component fancyHolograms$getText();

    @Invoker("setBackgroundColor")
    void fancyHolograms$setBackgroundColor(int color);

    @Invoker("setTextOpacity")
    void fancyHolograms$setTextOpacity(byte opacity);

    @Invoker("getFlags")
    byte fancyHolograms$getFlags();

    @Invoker("setFlags")
    void fancyHolograms$setFlags(byte flags);
}
