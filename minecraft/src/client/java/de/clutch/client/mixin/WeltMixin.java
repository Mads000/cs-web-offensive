package de.clutch.client.mixin;

import de.clutch.client.StadtWelt;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft warnt bei jeder Welt mit eigenem Generator vor experimentellen Einstellungen. Für die Clutch-Welt entfällt die Frage. */
@Mixin(WorldOpenFlows.class)
public class WeltMixin {
	@Inject(method = "askForBackup", at = @At("HEAD"), cancellable = true)
	private void clutch$ohneFrage(LevelStorageSource.LevelStorageAccess w, boolean alt, Runnable ja, Runnable nein, CallbackInfo c) { if (w.getLevelId().equals(StadtWelt.ORDNER)) { ja.run(); c.cancel(); } }
}
