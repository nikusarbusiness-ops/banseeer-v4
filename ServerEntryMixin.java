package de.serverbanmarker.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.serverbanmarker.BanTracker;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiplayerServerListWidget.ServerEntry.class)
public abstract class ServerEntryMixin {
	@Shadow @Final private ServerInfo server;

	/** Transparenter roter Hintergrund hinter gebannten Servern. */
	@Inject(method = "render", at = @At("HEAD"))
	private void serverbanmarker$background(DrawContext context, int mouseX, int mouseY, boolean hovered,
											float deltaTicks, CallbackInfo ci) {
		if (BanTracker.get(this.server.address) == null) return;
		MultiplayerServerListWidget.ServerEntry self = (MultiplayerServerListWidget.ServerEntry) (Object) this;
		int x = self.getContentX();
		int y = self.getContentY();
		int w = self.getContentWidth();
		int h = self.getContentHeight();
		context.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0x66CC0000);
		context.fill(x - 1, y - 1, x + 1, y + h + 1, 0xFFFF3030);
	}

	/** Schloss (Minecraft-Pixel-Look) ueber dem Server-Icon. */
	@Inject(method = "render", at = @At("RETURN"))
	private void serverbanmarker$lock(DrawContext context, int mouseX, int mouseY, boolean hovered,
									  float deltaTicks, CallbackInfo ci) {
		if (BanTracker.get(this.server.address) == null) return;
		MultiplayerServerListWidget.ServerEntry self = (MultiplayerServerListWidget.ServerEntry) (Object) this;
		int x = self.getContentX();
		int y = self.getContentY();

		// Icon leicht abdunkeln, damit das Schloss gut sichtbar ist
		context.fill(x, y, x + 32, y + 32, 0x88000000);

		final int OUT = 0xFF1A1A1A;   // Umrandung
		final int METAL = 0xFFB8B8B8; // Buegel
		final int METAL_D = 0xFF7A7A7A;
		final int GOLD = 0xFFE8B923;  // Koerper
		final int GOLD_D = 0xFF9C7A12;
		final int HOLE = 0xFF2A1A00;  // Schluesselloch

		// Buegel (Umrandung)
		context.fill(x + 9, y + 4, x + 23, y + 16, OUT);
		// Buegel (Metall)
		context.fill(x + 10, y + 5, x + 22, y + 16, METAL);
		context.fill(x + 10, y + 5, x + 22, y + 6, METAL_D);
		// Buegel-Loch
		context.fill(x + 13, y + 8, x + 19, y + 16, OUT);
		context.fill(x + 14, y + 9, x + 18, y + 16, 0x88000000);

		// Koerper (Umrandung)
		context.fill(x + 7, y + 14, x + 25, y + 29, OUT);
		// Koerper (Gold)
		context.fill(x + 8, y + 15, x + 24, y + 28, GOLD);
		context.fill(x + 8, y + 26, x + 24, y + 28, GOLD_D);
		context.fill(x + 8, y + 15, x + 10, y + 26, 0xFFF5D55C);

		// Schluesselloch
		context.fill(x + 15, y + 19, x + 17, y + 24, HOLE);
		context.fill(x + 14, y + 19, x + 18, y + 21, HOLE);
		context.fill(x + 15, y + 24, x + 17, y + 25, HOLE);
	}

	/** Servername: fett + rot, wenn gebannt. Nur LESEN des Feldes (GETFIELD). */
	@ModifyExpressionValue(method = "render",
			at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
					target = "Lnet/minecraft/client/network/ServerInfo;name:Ljava/lang/String;"))
	private String serverbanmarker$name(String original) {
		BanTracker.BanRecord r = BanTracker.get(this.server.address);
		if (r == null || original == null) return original;
		return "\u00a7c\u00a7l" + Formatting.strip(original) + "\u00a7r";
	}

	/** MOTD-Bereich: zeigt Bann-Status und Restdauer. Nur LESEN des Feldes (GETFIELD). */
	@ModifyExpressionValue(method = "render",
			at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
					target = "Lnet/minecraft/client/network/ServerInfo;label:Lnet/minecraft/text/Text;"))
	private Text serverbanmarker$label(Text original) {
		BanTracker.BanRecord r = BanTracker.get(this.server.address);
		if (r == null) return original;
		return Text.literal(BanTracker.describe(r)).formatted(Formatting.RED);
	}
}
