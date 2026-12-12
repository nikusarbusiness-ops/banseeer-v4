package de.serverbanmarker;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class ServerBanMarkerClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BanTracker.load();

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			ServerInfo info = handler.getServerInfo();
			if (info != null) {
				BanTracker.onJoined(info.address, info.name);
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> BanTracker.onLeftServer());

		// Erst wenn du ein paar Sekunden wirklich auf dem Server bleibst, gilt der Bann als aufgehoben.
		ClientTickEvents.END_CLIENT_TICK.register(client -> BanTracker.tick());

		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof TitleScreen) {
				// "Ban"-Button oben in der Mitte des Hauptmenues
				Screens.getButtons(screen).add(
						ButtonWidget.builder(banLabel(), b -> client.setScreen(new BanListScreen(screen)))
								.dimensions(scaledWidth / 2 - 45, 4, 90, 20).build());
			} else if (screen instanceof MultiplayerScreen) {
				addBanTab(client, screen, scaledWidth);
			}
		});
	}

	private static Text banLabel() {
		int count = BanTracker.list().size();
		return Text.literal(count > 0 ? "Ban (" + count + ")" : "Ban").formatted(Formatting.RED, Formatting.BOLD);
	}

	private static boolean isTab(ClickableWidget w) {
		String s = w.getMessage().getString().toLowerCase(Locale.ROOT).trim();
		return s.startsWith("favorites") || s.startsWith("friends") || s.startsWith("discover")
				|| s.startsWith("favoriten") || s.startsWith("freunde") || s.startsWith("entdecken");
	}

	/** Haengt einen "Ban"-Tab neben Favorites / Friends / Discover. Ohne diese Tabs: Button oben links. */
	private static void addBanTab(MinecraftClient client, Screen screen, int scaledWidth) {
		List<ClickableWidget> tabs = new ArrayList<>();
		for (ClickableWidget w : Screens.getButtons(screen)) {
			if (isTab(w)) tabs.add(w);
		}

		if (tabs.size() < 2) {
			Screens.getButtons(screen).add(
					ButtonWidget.builder(banLabel(), b -> client.setScreen(new BanListScreen(screen)))
							.dimensions(4, 4, 60, 20).build());
			return;
		}

		tabs.sort(Comparator.comparingInt(ClickableWidget::getX));
		int y = tabs.get(0).getY();
		int h = tabs.get(0).getHeight();
		int left = tabs.get(0).getX();
		ClickableWidget last = tabs.get(tabs.size() - 1);
		int right = last.getX() + last.getWidth();
		int gap = tabs.get(1).getX() - (tabs.get(0).getX() + tabs.get(0).getWidth());
		if (gap < 0 || gap > 20) gap = 8;

		int n = tabs.size() + 1;
		int newW = (right - left - gap * (n - 1)) / n;
		for (int i = 0; i < tabs.size(); i++) {
			tabs.get(i).setX(left + i * (newW + gap));
			tabs.get(i).setWidth(newW);
		}
		Screens.getButtons(screen).add(
				ButtonWidget.builder(banLabel(), b -> client.setScreen(new BanListScreen(screen)))
						.dimensions(left + tabs.size() * (newW + gap), y, newW, h).build());
	}
}
