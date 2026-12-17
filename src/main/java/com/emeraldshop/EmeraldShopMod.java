package com.emeraldshop;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EmeraldShopMod implements ModInitializer {
	public static final String MOD_ID = "emeraldshop";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Initializing Emerald Shop Mod (Minecraft 26.3)");

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				dispatcher.register(Commands.literal("shop")
						.executes(ctx -> {
							ServerPlayer player = ctx.getSource().getPlayerOrException();
							ShopMenu.open(player, "", 0);
							return 1;
						})
						.then(Commands.argument("search", StringArgumentType.greedyString())
								.executes(ctx -> {
									ServerPlayer player = ctx.getSource().getPlayerOrException();
									String query = StringArgumentType.getString(ctx, "search");
									ShopMenu.open(player, query, 0);
									return 1;
								}))));

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.getPlayer();
			Component shopBtn = Component.literal(" [Emerald Shop] ")
					.withStyle(s -> s.withColor(ChatFormatting.GREEN).withBold(true)
							.withClickEvent(new ClickEvent.RunCommand("/shop"))
							.withHoverEvent(new HoverEvent.ShowText(
									Component.literal("Click to open the Emerald Shop!"))));
			player.sendSystemMessage(Component.literal("Click ").withStyle(ChatFormatting.GOLD)
					.append(shopBtn)
					.append(Component.literal("or type /shop <item> to buy any survival item with Emeralds!")
							.withStyle(ChatFormatting.YELLOW)));
		});
	}
}
