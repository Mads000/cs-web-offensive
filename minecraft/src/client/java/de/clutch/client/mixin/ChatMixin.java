package de.clutch.client.mixin;

import de.clutch.client.Koop;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Die Internetadresse der eigenen Stadt kommt als Chatmeldung von e4mc. */
@Mixin(ChatComponent.class)
public class ChatMixin {
	@Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"))
	private void clutch$adresse(Component c, CallbackInfo i) { Koop.chat(c); }
}
