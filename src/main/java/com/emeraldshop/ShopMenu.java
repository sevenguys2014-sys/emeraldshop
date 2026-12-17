package com.emeraldshop;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

public final class ShopMenu {
	private static final int ITEMS_PER_PAGE = 45;

	private ShopMenu() {}

	public static void open(ServerPlayer player, String searchQuery, int page) {
		List<Item> items = ShopPricing.getSurvivalItems(searchQuery);
		int totalPages = Math.max(1, (int) Math.ceil(items.size() / (double) ITEMS_PER_PAGE));
		int safePage = Math.max(0, Math.min(totalPages - 1, page));

		String title = (searchQuery == null || searchQuery.isBlank())
				? "Emerald Shop (" + (safePage + 1) + "/" + totalPages + ")"
				: "Shop: \"" + searchQuery + "\" (" + (safePage + 1) + "/" + totalPages + ")";

		player.openMenu(new SimpleMenuProvider(
				(containerId, playerInv, p) -> new ShopContainerMenu(containerId, playerInv, player, items, searchQuery, safePage, totalPages),
				Component.literal(title)
		));
	}

	private static int countEmeralds(Inventory inv) {
		int total = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && stack.is(Items.EMERALD)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	private static boolean takeEmeralds(Inventory inv, int amount) {
		if (countEmeralds(inv) < amount) return false;
		int remaining = amount;
		for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && stack.is(Items.EMERALD)) {
				int take = Math.min(remaining, stack.getCount());
				stack.shrink(take);
				if (stack.isEmpty()) inv.setItem(i, ItemStack.EMPTY);
				remaining -= take;
			}
		}
		return true;
	}

	private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			ItemEntity entity = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack);
			player.level().addFreshEntity(entity);
		}
	}

	private static class ShopContainerMenu extends ChestMenu {
		private final ServerPlayer viewer;
		private final List<Item> items;
		private final String searchQuery;
		private final int page;
		private final int totalPages;

		ShopContainerMenu(int containerId, Inventory playerInv, ServerPlayer viewer,
				List<Item> items, String searchQuery, int page, int totalPages) {
			super(MenuType.GENERIC_9x6, containerId, playerInv, new SimpleContainer(54), 6);
			this.viewer = viewer;
			this.items = items;
			this.searchQuery = searchQuery;
			this.page = page;
			this.totalPages = totalPages;
			populate();
		}

		private void populate() {
			SimpleContainer cont = (SimpleContainer) getContainer();
			ItemStack filler = new ItemStack(Items.GLASS_PANE);
			filler.set(DataComponents.CUSTOM_NAME, Component.literal(" "));
			for (int i = 0; i < 54; i++) {
				cont.setItem(i, filler.copy());
			}

			int startIndex = page * ITEMS_PER_PAGE;
			for (int slot = 0; slot < ITEMS_PER_PAGE; slot++) {
				int idx = startIndex + slot;
				if (idx >= items.size()) {
					cont.setItem(slot, ItemStack.EMPTY);
					continue;
				}
				Item item = items.get(idx);
				int price = ShopPricing.getPrice(item);
				ItemStack display = new ItemStack(item);
				String name = display.getHoverName().getString();
				display.set(DataComponents.CUSTOM_NAME,
						Component.literal(name).withStyle(s -> s.withColor(ChatFormatting.WHITE).withItalic(false)));
				display.set(DataComponents.LORE, new ItemLore(List.of(
						Component.literal("Price: " + price + " Emerald" + (price == 1 ? "" : "s"))
								.withStyle(s -> s.withColor(ChatFormatting.GREEN).withBold(true).withItalic(false)),
						Component.literal("Left-click: Buy 1").withStyle(s -> s.withColor(ChatFormatting.YELLOW).withItalic(false)),
						Component.literal("Shift-click: Buy up to 16").withStyle(s -> s.withColor(ChatFormatting.AQUA).withItalic(false))
				)));
				cont.setItem(slot, display);
			}

			// Previous Page button (Slot 45)
			if (page > 0) {
				ItemStack prev = new ItemStack(Items.ARROW);
				prev.set(DataComponents.CUSTOM_NAME,
						Component.literal("Previous Page").withStyle(s -> s.withColor(ChatFormatting.YELLOW).withBold(true).withItalic(false)));
				cont.setItem(45, prev);
			}

			// Close button (Slot 48)
			ItemStack close = new ItemStack(Items.BARRIER);
			close.set(DataComponents.CUSTOM_NAME,
					Component.literal("Close Shop").withStyle(s -> s.withColor(ChatFormatting.RED).withBold(true).withItalic(false)));
			cont.setItem(48, close);

			// Emerald Balance (Slot 49)
			int balance = countEmeralds(viewer.getInventory());
			ItemStack bal = new ItemStack(Items.EMERALD);
			bal.set(DataComponents.CUSTOM_NAME,
					Component.literal("Your Emeralds: " + balance)
							.withStyle(s -> s.withColor(ChatFormatting.GREEN).withBold(true).withItalic(false)));
			bal.set(DataComponents.LORE, new ItemLore(List.of(
					Component.literal("Use /shop <item> to search!").withStyle(s -> s.withColor(ChatFormatting.GRAY).withItalic(false))
			)));
			cont.setItem(49, bal);

			// Next Page button (Slot 53)
			if (page < totalPages - 1) {
				ItemStack next = new ItemStack(Items.ARROW);
				next.set(DataComponents.CUSTOM_NAME,
						Component.literal("Next Page").withStyle(s -> s.withColor(ChatFormatting.YELLOW).withBold(true).withItalic(false)));
				cont.setItem(53, next);
			}
		}

		@Override
		public void clicked(int slotId, int button, ContainerInput containerInput, Player player) {
			if (!(player instanceof ServerPlayer serverPlayer)) return;

			if (slotId >= 0 && slotId < 54) {
				if (slotId == 45 && page > 0) {
					ShopMenu.open(serverPlayer, searchQuery, page - 1);
					return;
				}
				if (slotId == 53 && page < totalPages - 1) {
					ShopMenu.open(serverPlayer, searchQuery, page + 1);
					return;
				}
				if (slotId == 48) {
					serverPlayer.closeContainer();
					return;
				}
				if (slotId < ITEMS_PER_PAGE) {
					int idx = page * ITEMS_PER_PAGE + slotId;
					if (idx < items.size()) {
						Item item = items.get(idx);
						int maxStack = new ItemStack(item).getMaxStackSize();
						int qty = (containerInput == ContainerInput.QUICK_MOVE || button == 1)
								? Math.min(16, maxStack)
								: 1;
						int unitPrice = ShopPricing.getPrice(item);
						int totalCost = unitPrice * qty;

						if (takeEmeralds(serverPlayer.getInventory(), totalCost)) {
							giveOrDrop(serverPlayer, new ItemStack(item, qty));
							serverPlayer.level().playSound(null, serverPlayer.blockPosition(),
									SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.2f);
							serverPlayer.sendSystemMessage(Component.literal(
									"Bought " + qty + "x " + new ItemStack(item).getHoverName().getString()
											+ " for " + totalCost + " Emerald" + (totalCost == 1 ? "" : "s") + "!")
									.withStyle(ChatFormatting.GREEN));
							populate();
						} else {
							serverPlayer.level().playSound(null, serverPlayer.blockPosition(),
									SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8f, 1.0f);
							serverPlayer.sendSystemMessage(Component.literal(
									"Not enough Emeralds! Need " + totalCost + "x Emerald.")
									.withStyle(ChatFormatting.RED));
						}
					}
				}
				broadcastChanges();
				return;
			}

			if (containerInput == ContainerInput.QUICK_MOVE) {
				broadcastChanges();
				return;
			}
			super.clicked(slotId, button, containerInput, player);
		}

		@Override
		public ItemStack quickMoveStack(Player player, int index) {
			return ItemStack.EMPTY;
		}
	}
}
