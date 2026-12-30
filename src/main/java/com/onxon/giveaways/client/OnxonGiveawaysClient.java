package com.onxon.giveaways.client;

import com.onxon.giveaways.OnxonGiveaways;
import com.onxon.giveaways.client.hud.GiveawayHud;
import com.onxon.giveaways.client.ui.HubScreen;
import com.onxon.giveaways.client.ui.RaffleScreen;
import com.onxon.giveaways.client.ui.UiKit;
import com.onxon.giveaways.config.Settings;
import com.onxon.giveaways.giveaway.GiveawayManager;
import com.onxon.giveaways.giveaway.GiveawayManager.Phase;
import com.onxon.giveaways.giveaway.PaymentParser;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Client entrypoint: keybinds, chat payment listener, HUD and tick handling. */
public final class OnxonGiveawaysClient implements ClientModInitializer {
	private static KeyBinding keyDashboard;
	private static KeyBinding keyAccept;
	private static KeyBinding keyRaffle;
	private static KeyBinding keyHud;
	private static KeyBinding keyClose;

	@Override
	public void onInitializeClient() {
		KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(OnxonGiveaways.MOD_ID, "main"));
		// Defaults avoid common Minecraft controls. All are rebindable in Options > Controls.
		keyDashboard = register("dashboard", GLFW.GLFW_KEY_RIGHT_SHIFT, category);
		keyAccept = register("accept", GLFW.GLFW_KEY_F6, category);
		keyRaffle = register("raffle", GLFW.GLFW_KEY_F8, category);
		keyHud = register("hud", GLFW.GLFW_KEY_F7, category);
		keyClose = register("close", GLFW.GLFW_KEY_F9, category);

		ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
		ClientReceiveMessageEvents.GAME.register(this::onGameMessage);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> GiveawayManager.get().forceReset());
		HudRenderCallback.EVENT.register((context, tickCounter) -> GiveawayHud.render(context));
	}

	private static KeyBinding register(String id, int key, KeyBinding.Category category) {
		return KeyBindingHelper.registerKeyBinding(
				new KeyBinding("key.onxon-giveaways." + id, InputUtil.Type.KEYSYM, key, category));
	}

	private void onTick(MinecraftClient client) {
		GiveawayManager gm = GiveawayManager.get();
		gm.tick();
		GiveawayHud.tick();

		while (keyDashboard.wasPressed()) {
			if (client.currentScreen == null) {
				client.setScreen(new HubScreen());
			}
		}

		while (keyAccept.wasPressed()) {
			Phase phase = gm.phase();
			if (phase == Phase.IDLE || phase == Phase.FINISHED) {
				Settings s = Settings.get();
				if (gm.openEntries(s.giveawayTitle, s.prize, s.entryPrice, s.durationSeconds, s.maxParticipants)) {
					UiKit.feedback("Entries are open! Players pay: /pay " + s.payeeName + " " + s.entryPrice);
				} else {
					UiKit.feedback("Check the prize, price and duration in the giveaway settings.");
				}
			} else if (phase == Phase.ACCEPTING) {
				UiKit.feedback("Entries are already open.");
			} else {
				UiKit.feedback("Entries are closed for this giveaway.");
			}
		}

		while (keyRaffle.wasPressed()) {
			if (!(client.currentScreen instanceof RaffleScreen)) {
				startRaffle(client);
			}
		}

		while (keyHud.wasPressed()) {
			Settings s = Settings.get();
			s.hudVisible = !s.hudVisible;
			Settings.save();
		}

		while (keyClose.wasPressed()) {
			if (client.currentScreen instanceof com.onxon.giveaways.client.ui.GiveawayScreen) {
				client.setScreen(null);
			}
		}
	}

	/** Starts the wheel once entries are closed. Shared by the keybind and the dashboard button. */
	public static void startRaffle(MinecraftClient client) {
		GiveawayManager gm = GiveawayManager.get();
		if (gm.phase() == Phase.ACCEPTING) {
			UiKit.feedback("Entries are still open. Wait for the timer or close entries first.");
			return;
		}
		if (!gm.beginRaffle()) {
			UiKit.feedback("There is no closed giveaway with participants to draw from.");
			return;
		}
		client.setScreen(new RaffleScreen(gm.wheelEntries(), gm.winnerIndex(), Settings.get().wheelDurationSeconds));
	}

	private void onGameMessage(Text message, boolean overlay) {
		if (overlay) {
			return;
		}
		GiveawayManager gm = GiveawayManager.get();
		if (gm.phase() != Phase.ACCEPTING) {
			return;
		}
		PaymentParser.parse(message.getString())
				.ifPresent(payment -> gm.acceptPayment(payment.name(), payment.amount()));
	}
}
