package dev.adaptiveevolution.mixin;

import com.mojang.brigadier.CommandDispatcher;
import dev.adaptiveevolution.AdaptiveEvolution;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
abstract class CommandsMixin {
    @Shadow @Final
    private CommandDispatcher<CommandSourceStack> dispatcher;

    @Inject(method = "<init>(Lnet/minecraft/commands/Commands$CommandSelection;Lnet/minecraft/commands/CommandBuildContext;)V",
            at = @At("TAIL"))
    private void adaptiveEvolution$registerCommands(Commands.CommandSelection selection,
                                                    CommandBuildContext buildContext, CallbackInfo callback) {
        AdaptiveEvolution.registerCommands(dispatcher);
    }
}
