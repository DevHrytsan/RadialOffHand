package github.devhrytsan.radialoffhand.menu;

import github.devhrytsan.radialoffhand.compatibility.GuiGraphicsLayer;
import github.devhrytsan.radialoffhand.RadialOffHandMod;
import github.devhrytsan.radialoffhand.config.FileConfigHandler;
import github.devhrytsan.radialoffhand.config.UnequipPriority;
import github.devhrytsan.radialoffhand.utils.ClientPlayerUtils;
import github.devhrytsan.radialoffhand.utils.KeyInputUtils;
import github.devhrytsan.radialoffhand.utils.MathUtils;
import github.devhrytsan.radialoffhand.utils.MenuUtils;

//? if >=1.20.5 {
//? }

//? if <1.21.5 {

/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.GlStateManager;

*///? }

//? if >= 26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
 *///? } else {
import net.minecraft.client.gui.GuiGraphics;
//? }

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.ArrayList;

@SuppressWarnings({"ConstantConditions", "DataFlowIssue", "FieldMayBeFinal", "unused"})
public class MenuScreen extends Screen {

	protected static final float GLOBAL_UI_SCALE_FACTOR = 1f;
	protected static final float BASE_ITEM_RADIUS = 35f;
	protected static final float BASE_ITEM_SCALE_FACTOR = 1.5f;
	protected static final float CENTER_ITEM_SCALE_FACTOR = 3f;

	protected static final float NOT_SELECTED_ITEM_SCALE_FACTOR = 1f;
	protected static final float SELECTED_ITEM_SCALE_FACTOR = 1.5f;

	protected static final float MIN_RADIUS_IGNORE_MOUSE_FACTOR = 0.2f;
	protected static final float MAX_RADIUS_IGNORE_MOUSE_FACTOR = 6f;

	protected static final int MAX_SLOTS_COUNT = 36;
	protected static final int MIN_SLOTS_COUNT_FOR_SPACING = 14;
	protected static final int MAX_SLOTS_COUNT_FOR_SPACING = 25;

	protected static final int OFFHAND_SLOT_ID = 40;
	protected static final int OFFHAND_MENU_SLOT_ID = 45; // Offhand slot id in the player's inventory menu

	protected static final float SLOT_BORDER_SCALE_FACTOR = 1.2f;
	protected static final int SLOT_OUTER_BORDER_COLOR = 0xFFA0A0A0;
	protected static final int SLOT_OUTER_BORDER_SELECTED_COLOR = 0xFFFFFFFF;
	protected static final int SLOT_INNER_BORDER_COLOR = 0xFF000000;
	protected static final int SLOT_FILL_COLOR = 0x66000000; // Black at 40% opacity
	protected static final int SLOT_FILL_SELECTED_COLOR = 0x50FFFFFF; // White at 30% opacity

	private static float[] SPACING_PUSH = {0.0f, 8.0f, 5.0f, 4.0f, 2.0f, 1.0f};

	private List<Integer> slotsToDraw;
	private int totalItemsToDraw = 0;

	private boolean wasLeftMousePressed = false;
	private boolean wasRightMousePressed = false;
	private boolean wasMiddleMousePressed = false;

	// Inventory slot under the mouse in the last rendered frame, or -1
	private int hoveredSlot = -1;

	private final Minecraft client = Minecraft.getInstance();
	public static final MenuScreen INSTANCE = new MenuScreen();

	private GuiGraphicsLayer guiContextLayer;

	public boolean active = false;

	public MenuScreen() {
		super(Component.translatable("main.radialoffhand.title"));
		slotsToDraw = new ArrayList<>(MAX_SLOTS_COUNT);
		guiContextLayer = new GuiGraphicsLayer();
	}

	@Override
	public void init() {

	}

	@Override
	public void tick() {
		super.tick();

		if (FileConfigHandler.CONFIG_INSTANCE.toggleMode) {
			handleMouseClick();
		}

		if (FileConfigHandler.CONFIG_INSTANCE.useRightClickUnequip) {
			handleRightMouseClick();
		}

		handleMiddleMouseClick();
	}

	//? if >= 26.1 {
	/*@Override
	public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
		super.extractRenderState(context, mouseX, mouseY, delta);

		guiContextLayer.setContext(context);
		handleRender(guiContextLayer, mouseX, mouseY, delta);
	}
	@Override
	public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float delta) {

	}
	*///? } else {
	@Override
	public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);

		guiContextLayer.setContext(context);
		handleRender(guiContextLayer, mouseX, mouseY, delta);
	}

	//? if >=1.21.1 {
	@Override
	public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {

	}
	//? }

	//? }

	private void handleRender(GuiGraphicsLayer context, int mouseX, int mouseY, float delta) {

		//boolean isEnabled = FileConfigHandler.CONFIG_INSTANCE.modEnabled;
		boolean hasScreen = ClientPlayerUtils.getScreen(client) != null;
		boolean isPaused = !client.isPaused();

		if (hasScreen && isPaused) {

			prepareSlots(context, mouseX, mouseY, delta);
			renderBackgrounds(context, mouseX, mouseY, delta);
			renderItems(context, mouseX, mouseY, delta);
		}
	}

	@Override
	public void removed() { // Cleanup logic that runs automatically when Radial Menu closes

		super.removed();
		active = false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return true;
	}

	public void activate() {

		if (ClientPlayerUtils.getScreen(client) == null) {
			if (client != null && client.player != null) {
				int currentSlot = ClientPlayerUtils.getPlayerSelectedSlot(client.player);
			}

			// A button still held from before opening (e.g. mining) must not count as a click
			this.wasLeftMousePressed = KeyInputUtils.isHardwareKeyPressed(client.options.keyAttack, client.getWindow());
			this.wasRightMousePressed = KeyInputUtils.isHardwareKeyPressed(client.options.keyUse, client.getWindow());
			this.wasMiddleMousePressed = KeyInputUtils.isHardwareKeyPressed(client.options.keyPickItem, client.getWindow());
			this.hoveredSlot = -1;
			// So basically it works it only allows when the player is playing the game and not looking at another menu.
			active = true;
			ClientPlayerUtils.setScreen(client, INSTANCE);
		}
	}

	public void deactivate(int mouseX, int mouseY) {
		active = false;

		if (ClientPlayerUtils.getScreen(client) == INSTANCE) {
			ClientPlayerUtils.setScreen(client, null);
		}
	}

	public void selectAndDeactivate() {
		int scaledMouseX = (int) ClientPlayerUtils.getScaledMouseX(client);
		int scaledMouseY = (int) ClientPlayerUtils.getScaledMouseY(client);

		MenuScreen.INSTANCE.selectItem(scaledMouseX, scaledMouseY, 0);
		MenuScreen.INSTANCE.deactivate(scaledMouseX, scaledMouseY);
	}

	public void selectItem(int mouseX, int mouseY, int button) {
		if (client == null || client.player == null) return;

		int centerX = client.getWindow().getGuiScaledWidth() / 2;
		int centerY = client.getWindow().getGuiScaledHeight() / 2;

		float radius = GLOBAL_UI_SCALE_FACTOR * FileConfigHandler.CONFIG_INSTANCE.scaleFactor * BASE_ITEM_RADIUS;
		float minRadiusIgnore = radius * MIN_RADIUS_IGNORE_MOUSE_FACTOR;
		float maxRadiusIgnore = radius * MAX_RADIUS_IGNORE_MOUSE_FACTOR;

		if (totalItemsToDraw == 0 || slotsToDraw.isEmpty()) {
			return;
		}

		float anglePerItem = 360.0f / totalItemsToDraw;
		float halfAnglePerItem = anglePerItem * 0.5f;

		for (int i = 0; i < totalItemsToDraw; i++) {

			float angleDeg = anglePerItem * i - 90.0f;

			int realSlotIndex = slotsToDraw.get(i);

			float checkStart = MathUtils.normalizeAngle(angleDeg - halfAnglePerItem);
			float checkEnd = MathUtils.normalizeAngle(checkStart + anglePerItem);
			float adjustedMouseAngle = MathUtils.relativeAngle(centerX, centerY, mouseX, mouseY);

			float distanceFromCenter = MathUtils.calculateDistanceBetweenPoints(centerX, centerY, mouseX, mouseY);

			boolean mouseIn = MathUtils.betweenTwoValues(distanceFromCenter, minRadiusIgnore, maxRadiusIgnore) && MathUtils.isAngleBetween(adjustedMouseAngle, checkStart, checkEnd);

			if (mouseIn) {
				handleOffhandSelection(realSlotIndex);
				break;
			}

		}
	}

	private void prepareSlots(GuiGraphicsLayer context, int mouseX, int mouseY, float delta) {
		Player player = this.client.player;
		Inventory inventory = player.getInventory();

		slotsToDraw.clear();

		// Holding the key temporarily shows every item, so filtered-out items can be marked as consumables
		boolean showAllItems = RadialOffHandMod.SHOW_ALL_ITEMS_KEY != null
				&& KeyInputUtils.isHardwareKeyPressed(RadialOffHandMod.SHOW_ALL_ITEMS_KEY, client.getWindow());

		for (int i = 0; i < MAX_SLOTS_COUNT; i++) {

			boolean isHotbarSlot = Inventory.isHotbarSlot(i);

			ItemStack stack = inventory.getItem(i);

			if (FileConfigHandler.CONFIG_INSTANCE.hideEmptySlots && stack.isEmpty()) {
				continue;
			}

			if (showAllItems) {
				slotsToDraw.add(i);
				continue;
			}

			// Slots the player picked to hide never show, not even consumables
			if (FileConfigHandler.CONFIG_INSTANCE.getHiddenSlots().contains(i)) {
				continue;
			}

			boolean isExcluded = isHotbarSlot ? FileConfigHandler.CONFIG_INSTANCE.excludeHotbar : FileConfigHandler.CONFIG_INSTANCE.excludeInventory;
			if (isExcluded) {
				boolean isConsumable = !stack.isEmpty() && MenuUtils.isConsumable(stack);
				boolean keepConsumables = isHotbarSlot ? FileConfigHandler.CONFIG_INSTANCE.showConsumablesFromHotbar : FileConfigHandler.CONFIG_INSTANCE.showConsumablesFromInventory;

				// An excluded hotbar or inventory still shows its consumables when that option is on
				if (!(keepConsumables && isConsumable)) {
					continue;
				}
			}

			if (FileConfigHandler.CONFIG_INSTANCE.onlyShowConsumables && !stack.isEmpty()) {
				if (!MenuUtils.isConsumable(stack)) {
					continue;
				}
			}

			slotsToDraw.add(i);
		}

		if (FileConfigHandler.CONFIG_INSTANCE.usePrioritySort) {
			slotsToDraw.sort((slotIndexA, slotIndexB) -> {
				ItemStack stackA = inventory.getItem(slotIndexA);
				ItemStack stackB = inventory.getItem(slotIndexB);

				// Get category priority (lower number = appears first)
				int categoryA = MenuUtils.getItemCategoryOrder(stackA);
				int categoryB = MenuUtils.getItemCategoryOrder(stackB);

				if (categoryA != categoryB) {
					return Integer.compare(categoryA, categoryB);
				}
				// If categories are the same, sort by item name to keep it
				return stackA.getHoverName().getString().compareTo(stackB.getHoverName().getString());
			});
		}
		totalItemsToDraw = slotsToDraw.size();
	}

	private void renderBackgrounds(GuiGraphicsLayer context, int mouseX, int mouseY, float delta) {

		if (!FileConfigHandler.CONFIG_INSTANCE.useMenuBackgroundEffects) {
			return;
		}

		//? if <1.21.1 {
        /*
        int color = 0x80000000;
        context.pushMatrix();
        context.fill(0, 0, this.width, this.height, color);
        context.popMatrix();
        */
		//? } else {
		//? if >= 26.1 {
        /*
        super.extractBackground(context.unwrap(), mouseX, mouseY, delta);
        */
		//? } else {
		super.renderBackground(context.unwrap(), mouseX, mouseY, delta);
		//? }
		//? }
	}

	private void renderItems(GuiGraphicsLayer context, int mouseX, int mouseY, float delta) {
		var clientWindow = client.getWindow();
		Player player = this.client.player;
		Inventory inventory = player.getInventory();
		var textRenderer = client.font;
		int centerX = clientWindow.getGuiScaledWidth() / 2;
		int centerY = clientWindow.getGuiScaledHeight() / 2;

		float radius = GLOBAL_UI_SCALE_FACTOR * FileConfigHandler.CONFIG_INSTANCE.scaleFactor * BASE_ITEM_RADIUS;
		float minRadiusIgnore = radius * MIN_RADIUS_IGNORE_MOUSE_FACTOR;
		float maxRadiusIgnore = radius * MAX_RADIUS_IGNORE_MOUSE_FACTOR;

		float anglePerItem = 360f / totalItemsToDraw;
		float halfAnglePerItem = anglePerItem * 0.5f;

		int selectedIndex = -1;
		ItemStack selectedStack = ItemStack.EMPTY;

		float adjustedMouseAngle = MathUtils.relativeAngle(centerX, centerY, mouseX, mouseY);
		float distanceFromCenter = MathUtils.calculateDistanceBetweenPoints(centerX, centerY, mouseX, mouseY);
		boolean isInRadius = MathUtils.betweenTwoValues(distanceFromCenter, minRadiusIgnore, maxRadiusIgnore);

		if (isInRadius) {
			for (int i = 0; i < totalItemsToDraw; i++) {
				float angleDeg = anglePerItem * i - 90.0f;
				float checkStart = MathUtils.normalizeAngle(angleDeg - halfAnglePerItem);
				float checkEnd = MathUtils.normalizeAngle(checkStart + anglePerItem);

				if (MathUtils.isAngleBetween(adjustedMouseAngle, checkStart, checkEnd)) {
					selectedIndex = i;
					selectedStack = inventory.getItem(slotsToDraw.get(i));
					break;
				}
			}
		}

		hoveredSlot = selectedIndex != -1 ? slotsToDraw.get(selectedIndex) : -1;

		float radialPopOut = 8f;

		float settingsScale = 3.0f / FileConfigHandler.CONFIG_INSTANCE.scaleFactor;
		float itemCountScale = MathUtils.inverseLerp(MIN_SLOTS_COUNT_FOR_SPACING, MAX_SLOTS_COUNT_FOR_SPACING, totalItemsToDraw);
		float scaleFactor = settingsScale * itemCountScale;

		for (int i = 0; i < totalItemsToDraw; i++) {
			float angleDeg = anglePerItem * i - 90.0f;
			boolean isSelected = (i == selectedIndex);

			float currentRadius = radius;

			if (selectedIndex != -1) {
				if (isSelected) {
					currentRadius += radialPopOut;
				} else {
					if (MIN_SLOTS_COUNT_FOR_SPACING < totalItemsToDraw) {
						// Creates a "gap" for the selected item.
						int diff = i - selectedIndex;
						int halfTotal = totalItemsToDraw / 2;

						// Handle wrap-around
						if (diff > halfTotal) diff -= totalItemsToDraw;
						if (diff < -halfTotal) diff += totalItemsToDraw;

						int absDiff = Math.abs(diff);

						if (absDiff > 0 && absDiff < SPACING_PUSH.length) {
							float push = SPACING_PUSH[absDiff] * scaleFactor;

							if (diff > 0) {
								angleDeg += push;
							} else if (diff < 0) {
								angleDeg -= push;
							}
						}
					}
				}
			}
			int realSlotIndex = slotsToDraw.get(i);
			ItemStack stack = inventory.getItem(realSlotIndex);

			double angleRad = Math.toRadians(angleDeg);
			int x = (int) (centerX + currentRadius * Math.cos(angleRad));
			int y = (int) (centerY + currentRadius * Math.sin(angleRad));

			int renderX = x - 8;
			int renderY = y - 8;

			boolean showSlots = FileConfigHandler.CONFIG_INSTANCE.showSlotBackground;
			float baseScale = BASE_ITEM_SCALE_FACTOR * NOT_SELECTED_ITEM_SCALE_FACTOR;

			// With slots on, the highlighted frame marks the selection, so the item keeps its size and stays inside it
			float scale = isSelected && !showSlots ? BASE_ITEM_SCALE_FACTOR * SELECTED_ITEM_SCALE_FACTOR : baseScale;

			if (showSlots) {
				// Drawn in its own matrix so every frame has the same size
				context.pushMatrix();
				context.translate(renderX + 8, renderY + 8, 0);
				context.scaleMatrix(baseScale, baseScale, 1);
				context.translate(-8, -8, 0);
				renderSlotBorder(context, isSelected);
				context.popMatrix();
			}

			context.pushMatrix();

			context.translate(renderX + 8, renderY + 8, 0);
			context.scaleMatrix(scale, scale, 1);
			context.translate(-8, -8, 0);

			context.renderItem(stack, 0, 0);
			context.renderItemDecoration(textRenderer, stack, 0, 0);

			context.popMatrix();

		}

		if (FileConfigHandler.CONFIG_INSTANCE.useCenterItemPreview && !selectedStack.isEmpty()) {
			renderCenterItem(context, selectedStack);
		}
	}

	// Draws an 18x18 slot frame (light outer border, dark inner border, translucent fill),
	// scaled around the item's center. Expects the matrix to be at the item's 16x16 origin.
	private void renderSlotBorder(GuiGraphicsLayer context, boolean isSelected) {
		context.pushMatrix();
		context.translate(8, 8, 0);
		context.scaleMatrix(SLOT_BORDER_SCALE_FACTOR, SLOT_BORDER_SCALE_FACTOR, 1);
		context.translate(-9, -9, 0);

		context.fill(2, 2, 16, 16, isSelected ? SLOT_FILL_SELECTED_COLOR : SLOT_FILL_COLOR);
		renderFrame(context, 1, 1, 17, 17, SLOT_INNER_BORDER_COLOR);
		renderFrame(context, 0, 0, 18, 18, isSelected ? SLOT_OUTER_BORDER_SELECTED_COLOR : SLOT_OUTER_BORDER_COLOR);

		context.popMatrix();
	}

	private void renderFrame(GuiGraphicsLayer context, int minX, int minY, int maxX, int maxY, int color) {
		context.fill(minX, minY, maxX, minY + 1, color);
		context.fill(minX, maxY - 1, maxX, maxY, color);
		context.fill(minX, minY + 1, minX + 1, maxY - 1, color);
		context.fill(maxX - 1, minY + 1, maxX, maxY - 1, color);
	}

	private void renderCenterItem(GuiGraphicsLayer context, ItemStack itemStack) {
		if (itemStack.isEmpty()) return;

		boolean showDescription = FileConfigHandler.CONFIG_INSTANCE.useCenterPreviewDescription;

		var clientWindow = client.getWindow();
		Player player = this.client.player;
		var textRenderer = client.font;

		float centerScale = CENTER_ITEM_SCALE_FACTOR;
		float itemSize = centerScale * 16;
		float halfItemSize = itemSize * 0.5f;

		int centerX = clientWindow.getGuiScaledWidth() / 2;
		int screenCenterY = clientWindow.getGuiScaledHeight() / 2;

		List<Component> tooltip = MenuUtils.getTooltipLines(itemStack, client);

		int fontHeight = textRenderer.lineHeight;

		int maxLinesToDraw = Math.min(tooltip.size(), 4);
		int descriptionLines = Math.max(0, maxLinesToDraw - 1);

		// Total Item Height(aka block)
		float totalHeight = itemSize;
		// Gap (5) + Height of the Item Name
		totalHeight += 5 + fontHeight;

		if (showDescription && descriptionLines > 0) {
			// Gap (4) + Height of all text + Spacing between lines (2)
			totalHeight += 4 + (descriptionLines * fontHeight) + ((descriptionLines - 1) * 2);
		}

		// Shift the starting point up by half the total height
		float startY = screenCenterY - (totalHeight / 2f);

		// Render the item
		float itemCenterY = startY + halfItemSize;

		context.pushMatrix();
		context.translate(centerX, itemCenterY, 0);
		context.scaleMatrix(centerScale, centerScale, 1);
		context.translate(-8, -8, 0);

		context.renderItem(itemStack, 0, 0);
		context.renderItemDecoration(textRenderer, itemStack, 0, 0);

		context.popMatrix();

		// Render name
		String itemName = itemStack.getHoverName().getString();
		int textWidth = textRenderer.width(itemName);

		// Cast to int  so the text rendering stays pixel perfect
		int nameY = (int) (itemCenterY + halfItemSize + 5);

		context.drawString(textRenderer, itemName, centerX - (textWidth / 2), nameY, 0xFFFFFFFF, true);

		// Render Description
		if (showDescription && descriptionLines > 0) {
			int currentDescriptionY = nameY + fontHeight + 4;

			for (int i = 1; i < maxLinesToDraw; i++) {
				Component line = tooltip.get(i);
				int lineWidth = textRenderer.width(line);

				context.drawString(textRenderer, line, centerX - (lineWidth / 2), currentDescriptionY, 0xFFFFFFFF, true);

				currentDescriptionY += fontHeight + 2;
			}
		}
	}


	private void handleOffhandSelection(int sourceSlot) {
		if (sourceSlot >= 0 && sourceSlot < 9) {

			int previousSelected = ClientPlayerUtils.getPlayerSelectedSlot(client.player);
			ClientPlayerUtils.setPlayerSelectedSlot(client.player, sourceSlot);
			client.getConnection().send(new ServerboundSetCarriedItemPacket(sourceSlot));

			client.getConnection().send(new ServerboundPlayerActionPacket(
					ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND,
					BlockPos.ZERO,
					Direction.DOWN
			));

			ClientPlayerUtils.setPlayerSelectedSlot(client.player, previousSelected);
			client.getConnection().send(new ServerboundSetCarriedItemPacket(previousSelected));

		} else {
			ClientPlayerUtils.handleMouseClickSwap(client, OFFHAND_SLOT_ID, sourceSlot);
		}
	}

	// Moves the offhand item back into the inventory: first onto matching partial stacks, then into an empty slot,
	// each in the configured priority order. Returns false (and leaves the item in place) when the offhand is empty
	// or the whole stack does not fit.
	private boolean unequipOffhand() {
		if (client == null || client.player == null || client.getConnection() == null) return false;

		ItemStack offhand = client.player.getOffhandItem();
		if (offhand.isEmpty()) return false;

		Inventory inventory = client.player.getInventory();
		List<Integer> order = getUnequipSlotOrder();

		List<Integer> partialSlots = new ArrayList<>();
		int partialSpace = 0;
		int emptySlot = -1;

		for (int slot : order) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty()) {
				if (emptySlot == -1) emptySlot = slot;
			} else if (MenuUtils.canStack(stack, offhand) && stack.getCount() < stack.getMaxStackSize()) {
				partialSlots.add(slot);
				partialSpace += stack.getMaxStackSize() - stack.getCount();
			}
		}

		boolean fitsIntoPartials = partialSpace >= offhand.getCount();
		if (!fitsIntoPartials && emptySlot == -1) return false;

		if (partialSlots.isEmpty()) {
			// Swapping the offhand with an empty slot moves the item there
			handleOffhandSelection(emptySlot);
			return true;
		}

		// Pick the stack up, drop it onto each partial stack until it is used up, then put the rest into the empty slot
		ClientPlayerUtils.handleMouseClickPickup(client, OFFHAND_MENU_SLOT_ID);
		for (int slot : partialSlots) {
			if (client.player.inventoryMenu.getCarried().isEmpty()) break;
			ClientPlayerUtils.handleMouseClickPickup(client, toMenuSlotId(slot));
		}
		if (!client.player.inventoryMenu.getCarried().isEmpty()) {
			// Something went out of sync: put whatever is left back into the offhand rather than leave it on the cursor
			ClientPlayerUtils.handleMouseClickPickup(client, emptySlot != -1 ? toMenuSlotId(emptySlot) : OFFHAND_MENU_SLOT_ID);
		}
		return true;
	}

	// Inventory indices in the order an unequipped item should go to
	private List<Integer> getUnequipSlotOrder() {
		boolean hotbarFirst = FileConfigHandler.CONFIG_INSTANCE.getUnequipPriority() == UnequipPriority.HOTBAR_FIRST;
		List<Integer> order = new ArrayList<>(36);
		int[][] ranges = hotbarFirst ? new int[][]{{0, 9}, {9, 36}} : new int[][]{{9, 36}, {0, 9}};
		for (int[] range : ranges) {
			for (int i = range[0]; i < range[1]; i++) order.add(i);
		}
		return order;
	}

	// Player inventory menu ids: main inventory 9-35 keeps its index, hotbar 0-8 sits at 36-44
	private static int toMenuSlotId(int inventorySlot) {
		return inventorySlot < 9 ? inventorySlot + 36 : inventorySlot;
	}

	// Middle click (the Pick Block key) on a hovered item toggles whether it counts as a consumable
	private void handleMiddleMouseClick() {
		var keyPickItem = Minecraft.getInstance().options.keyPickItem;
		boolean isMiddleMousePressed = KeyInputUtils.isHardwareKeyPressed(keyPickItem, client.getWindow());

		// The consumable list only matters while one of the consumable filters is on
		boolean isConsumableFilterOn = FileConfigHandler.CONFIG_INSTANCE.onlyShowConsumables || FileConfigHandler.CONFIG_INSTANCE.excludeHotbar;

		if (isMiddleMousePressed && !wasMiddleMousePressed && isConsumableFilterOn && hoveredSlot != -1 && client.player != null) {
			ItemStack stack = client.player.getInventory().getItem(hoveredSlot);

			if (!stack.isEmpty()) {
				boolean isConsumable = MenuUtils.toggleConsumable(stack);
				String messageKey = isConsumable ? "message.radialoffhand.consumable.added" : "message.radialoffhand.consumable.removed";
				ClientPlayerUtils.setOverlayMessage(client, Component.translatable(messageKey, stack.getHoverName()));
			}
		}

		wasMiddleMousePressed = isMiddleMousePressed;
	}

	private void handleRightMouseClick() {
		var keyUse = Minecraft.getInstance().options.keyUse;
		boolean isRightMousePressed = KeyInputUtils.isHardwareKeyPressed(keyUse, client.getWindow());

		if (isRightMousePressed && !wasRightMousePressed) {
			if (unequipOffhand()) {
				deactivate(0, 0);
			}
		}

		wasRightMousePressed = isRightMousePressed;
	}

	private void handleMouseClick() {
		var clientWindow = client.getWindow();

		var keyAttack = Minecraft.getInstance().options.keyAttack;
		boolean isLeftMousePressed = KeyInputUtils.isHardwareKeyPressed(keyAttack, clientWindow);

		// This is not the best approach.
		// It could be done using Screen events (like mousePressed, etc.),
		// but due to differences between versions, it becomes a backward compatibility nightmare in code.

		if (isLeftMousePressed && !wasLeftMousePressed) {
			MenuScreen.INSTANCE.selectAndDeactivate();
		}

		wasLeftMousePressed = isLeftMousePressed;
	}
}
