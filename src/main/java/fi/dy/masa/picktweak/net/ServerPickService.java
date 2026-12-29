package fi.dy.masa.picktweak.net;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import fi.dy.masa.picktweak.Reference;
import fi.dy.masa.picktweak.net.PbpPayloads.*;
import fi.dy.masa.picktweak.pick.EntityPickBuilder;
import fi.dy.masa.picktweak.util.BlockItems;
import fi.dy.masa.picktweak.util.ItemNbtMarker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.TagValueOutput;
import org.slf4j.Logger;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 服务端拾取服务：接收客户端的拾取请求，权威地算出物品并发放给玩家。
 */
public final class ServerPickService {

	private static final Logger LOGGER = LogUtils.getLogger();

	/** 每玩家令牌桶：限制单位时间内的拾取 / 发放 / 天体请求数。 */
	private static final Map<UUID, TokenBucket> RATE_LIMIT = new ConcurrentHashMap<>();
	/** 令牌桶条目数的清理阈值。 */
	private static final int MAX_TRACKED_BUCKETS = 1024;
	/** 令牌桶空闲多久后清理（纳秒）。 */
	private static final long BUCKET_IDLE_NANOS = 300_000_000_000L;

	private ServerPickService() {
	}

	/**
	 * 每玩家令牌桶限流。
	 *
	 * @return false 表示超出速率，调用方应静默丢弃这次请求
	 */
	private static boolean allowRequest(ServerPlayer player) {
		PbpServerConfig config = PbpServerConfig.get();
		int rate = Math.max(1, Math.min(200, config.rateLimitPerSecond));
		long now = System.nanoTime();

		pruneBuckets(now);
		return RATE_LIMIT.computeIfAbsent(player.getUUID(), id -> new TokenBucket(now)).tryConsume(now, rate);
	}

	private static void pruneBuckets(long now) {
		if (RATE_LIMIT.size() <= MAX_TRACKED_BUCKETS) {
			return;
		}

		RATE_LIMIT.entrySet().removeIf(entry -> entry.getValue().isIdle(now, BUCKET_IDLE_NANOS));
	}

	/** 简单令牌桶：容量等于每秒速率，允许最多 1 秒的突发。 */
	private static final class TokenBucket {
		private double tokens;
		private long lastRefill;
		private long lastUsed;

		private TokenBucket(long now) {
			// 初始只给 1 个令牌，避免登录瞬间被一波请求打爆
			this.tokens = 1.0D;
			this.lastRefill = now;
			this.lastUsed = now;
		}

		private synchronized boolean tryConsume(long now, int rate) {
			double elapsed = (now - this.lastRefill) / 1_000_000_000.0D;
			this.tokens = Math.min(rate, this.tokens + elapsed * rate);
			this.lastRefill = now;
			this.lastUsed = now;

			if (this.tokens < 1.0D) {
				return false;
			}

			this.tokens -= 1.0D;
			return true;
		}

		private synchronized boolean isIdle(long now, long idleNanos) {
			return now - this.lastUsed > idleNanos;
		}
	}

	/**
	 * 判断是否允许把流体拾取为桶。客户端开关必须开启；创造模式不要求服务端额外许可，
	 * 生存模式则仍要求管理员开启服务端 pickFluids。
	 */
	public static boolean isFluidPickAllowed(boolean clientPickFluids, boolean creative, boolean serverPickFluids) {
		return clientPickFluids && (creative || serverPickFluids);
	}

	public static void handle(ServerPlayer player, PickRequest request) {
		if (!allowRequest(player)) {
			report(player, request, "rate");
			return;
		}
		switch (request.action()) {
			case PickBlock p -> handlePickBlock(player, request, p.pos(), p.includeData(), p.includeState(), p.pickFluids());
			case PickEntity p -> handlePickEntity(player, request, p.entityId(), p.includeData());
			case PickFrameItem p -> handlePickFrameItem(player, request, p.entityId(), p.includeNbt());
			case PickCelestial p -> handlePickCelestial(player, request, p.kind());
			case GiveTool p -> handleGiveTool(player, request, p.request());
			default -> throw new IllegalArgumentException("Unknown pick action");
		}
	}

	private static void report(ServerPlayer player, PickRequest options, String result, Object... args) {
		if (options.feedback() || options.action() instanceof GiveTool) {
			warn(player, "picktweak.message." + result, args);
		}
	}

	/** 处理拾取方块的请求。 */
	private static void handlePickBlock(ServerPlayer player, PickRequest options, BlockPos pos, boolean includeData, boolean includeState,
			boolean clientPickFluids) {

		ServerLevel level = player.level();
		PbpServerConfig config = PbpServerConfig.get();
		if (!level.isLoaded(pos)) {
			report(player, options, "unavailable");
			return;
		}
		if (!withinDistance(player, pos, config.maxPickDistance)) {
			report(player, options, "range");
			return;
		}

		BlockState state = level.getBlockState(pos);
		ItemStack stack = ItemStack.EMPTY;

		String override = PbpOverrides.getBlockOverride(blockId(state));
		if (override != null) {
			stack = ItemStackParser.parse(override, level.registryAccess());
		}
		if (stack.isEmpty()) {
			// 火 / 灵魂火 → 打火石
			stack = BlockItems.firePickItem(state);
		}
		// 客户端开关始终由玩家控制；创造模式允许直接拾取，生存模式仍需服务端管理员许可。
		if (stack.isEmpty() && isFluidPickAllowed(clientPickFluids, player.hasInfiniteMaterials(), config.pickFluids)) {
			// 流体（和粉雪）拾取成装满的桶
			stack = BlockItems.fluidBucket(state);
		}
		if (stack.isEmpty()) {
			stack = state.getCloneItemStack(level, pos, includeData && config.allowIncludeData);
		}
		if (stack.isEmpty()) {
			report(player, options, "unavailable");
			return;
		}
		// 刷怪笼默认带 NBT（SpawnData / SpawnPotentials），否则放下后是空笼子
		if ((includeData || BlockItems.isSpawner(state)) && config.allowIncludeData) {
			attachBlockEntityData(level, state, pos, stack);
		}
		if (includeState && config.allowStateProperties) {
			attachBlockState(stack, state);

			if (!state.getProperties().isEmpty()) {
				// 带方块状态的物品加一行紫色 +状态 副标题
				ItemNbtMarker.markState(stack);
			}
		}
		give(player, options, stack);
	}

	/** 处理拾取实体的请求。 */
	private static void handlePickEntity(ServerPlayer player, PickRequest options, int entityId, boolean includeData) {

		ServerLevel level = player.level();
		PbpServerConfig config = PbpServerConfig.get();
		Entity entity = level.getEntity(entityId);
		if (entity == null) {
			report(player, options, "unavailable");
			return;
		}
		if (!player.isWithinEntityInteractionRange(entity, config.maxEntityPickDistance)) {
			report(player, options, "range");
			return;
		}

		ItemStack stack = ItemStack.EMPTY;
		String override = PbpOverrides.getEntityOverride(entityId(entity));
		if (override != null) {
			stack = ItemStackParser.parse(override, level.registryAccess());
		}
		if (stack.isEmpty()) {
			// 统一构建器（客户端回退同源）：
			// 普通拾取按配置给头颅 / 刷怪蛋 / 本体物品；
			// Ctrl 拾取则写入 minecraft:entity_data，放下后还原实体数据。
			stack = EntityPickBuilder.build(level, entity,
					includeData && config.allowIncludeData, config.preferEntityHeads && options.heads());
		}
		if (stack.isEmpty()) {
			report(player, options, "unavailable");
			return;
		}
		give(player, options, stack);
	}

	/**
	 * 拾取物品展示框（含发光展示框）里显示的物品。
	 *
	 * <p>创造模式下保留药水箭效果和头颅身份。Alt 请求完整物品，Ctrl 由实体路径处理。</p>
	 */
	private static void handlePickFrameItem(ServerPlayer player, PickRequest options, int entityId, boolean includeNbt) {

		ServerLevel level = player.level();
		PbpServerConfig config = PbpServerConfig.get();
		Entity entity = level.getEntity(entityId);

		if (!(entity instanceof ItemFrame frame)) {
			report(player, options, "unavailable");
			return;
		}
		if (!player.isWithinEntityInteractionRange(entity, config.maxEntityPickDistance)) {
			report(player, options, "range");
			return;
		}

		ItemStack displayed = frame.getItem();

		if (displayed.isEmpty()) {
			report(player, options, "unavailable");
			return;
		}

		ItemStack stack = frameStack(displayed, player.hasInfiniteMaterials(), includeNbt, config.allowIncludeData);

		if (stack.isEmpty()) {
			report(player, options, "unavailable");
			return;
		}

		give(player, options, stack);
	}

	/** 普通中键只复制决定物品变种的组件，避免连带复制名称、附魔等无关数据。 */
	static ItemStack frameStack(ItemStack displayed, boolean creative, boolean full, boolean allowData) {
		if (full && allowData) return displayed.copy();
		ItemStack result = new ItemStack(displayed.getItem());
		if (!creative || !allowData) return result;
		if (displayed.getItem() == Items.PLAYER_HEAD) {
			result.copyFrom(DataComponents.PROFILE, displayed);
		} else if (displayed.getItem() == Items.TIPPED_ARROW) {
			result.copyFrom(DataComponents.POTION_CONTENTS, displayed);
			result.copyFrom(DataComponents.POTION_DURATION_SCALE, displayed);
		}
		return result;
	}

	/**
	 * 处理拾取太阳 / 月亮的请求。
	 *
	 * <p>26.3 的太阳 / 月亮只是天空渲染层画出来的贴图，既不是方块也不是实体，
	 * 所以由客户端判断视线方向，服务端按配置发放对应的物品。</p>
	 */
	private static void handlePickCelestial(ServerPlayer player, PickRequest options, String kind) {

		PbpServerConfig config = PbpServerConfig.get();

		if (!config.allowCelestial) {
			report(player, options, "unavailable");
			return;
		}

		String normalized = kind == null ? "" : kind.trim().toLowerCase(Locale.ROOT);

		// 只接受 sun / moon，非法 kind 静默丢弃
		if (!"sun".equals(normalized) && !"moon".equals(normalized)) {
			return;
		}

		// 手持光源方块时：按光照等级循环发放（太阳 / 月亮都是光源方块）
		int heldLevel = BlockItems.lightLevel(player.getMainHandItem());

		if (heldLevel < 0) {
			heldLevel = BlockItems.lightLevel(player.getOffhandItem());
		}

		if (heldLevel >= 0) {
			int next = BlockItems.nextLightLevel(heldLevel);
			if (!give(player, options, BlockItems.lightBlock(next))) return;
			player.sendSystemMessage(Component.translatable("picktweak.message.light_level", next));
			return;
		}

		String itemId = "moon".equals(normalized) ? config.moonItem : config.sunItem;
		Identifier id = Identifier.tryParse(itemId);
		Item item = id == null ? null : BuiltInRegistries.ITEM.getValue(id);

		if (item == null) {
			warn(player, "picktweak.command.generate_failed", itemId);
			return;
		}

		give(player, options, new ItemStack(item));
	}

	/** 处理客户端请求发放工具 / 武器。 */
	private static void handleGiveTool(ServerPlayer player, PickRequest options, String request) {

		PbpServerConfig config = PbpServerConfig.get();

		if (!config.allowClientGive) {
			warn(player, "picktweak.message.give_denied");
			return;
		}

		if (config.requireOpForGive && !PbpServerNetworking.isModerator(player)) {
			warn(player, "picktweak.message.give_denied");
			return;
		}

		try {
			JsonObject json = JsonParser.parseString(request).getAsJsonObject();
			String kind = json.has("kind") ? json.get("kind").getAsString() : "";
			boolean weapon = json.has("weapon") && json.get("weapon").getAsBoolean();
			Map<String, String> items = weapon ? config.weaponItems : config.toolItems;
			String itemId = items.get(kind);
			if (itemId == null) {
				warn(player, "picktweak.command.unknown_type", kind);
				return;
			}
			Identifier id = Identifier.tryParse(itemId);
			Item item = id == null ? null : BuiltInRegistries.ITEM.getValue(id);
			if (item == null) {
				warn(player, "picktweak.command.generate_failed", kind);
				return;
			}
			ItemStack stack = new ItemStack(item);
			applyEnchantments(player.level(), stack, json, config.maxEnchantLevel);
			give(player, options, stack);
		} catch (Exception e) {
			report(player, options, "unavailable");
			LOGGER.warn("[{}] 处理 give 请求失败", Reference.MOD_NAME, e);
		}
	}

	/** 附魔：只接受注册表里存在的附魔，等级受服务端上限约束。 */
	private static void applyEnchantments(ServerLevel level, ItemStack stack, JsonObject json, int maxLevel) {
		if (!json.has("enchantments") || !json.get("enchantments").isJsonObject()) {
			return;
		}
		HolderLookup.RegistryLookup<Enchantment> lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		JsonObject enchants = json.getAsJsonObject("enchantments");
		EnchantmentHelper.updateEnchantments(stack, mutable -> {
			for (Map.Entry<String, JsonElement> entry : enchants.entrySet()) {
				Identifier enchantId = Identifier.tryParse(entry.getKey());
				if (enchantId == null) {
					continue;
				}
				Optional<Holder.Reference<Enchantment>> holder = lookup.get(ResourceKey.create(Registries.ENCHANTMENT, enchantId));

				if (holder.isEmpty()) {
					continue;
				}

				int requested;

				try {
					requested = entry.getValue().getAsInt();
				} catch (RuntimeException e) {
					continue;
				}

				int clamped = Math.max(1, Math.min(maxLevel, requested));
				mutable.set(holder.get(), clamped);
			}
		});
	}

	/** 附上方块实体的数据。 */
	private static void attachBlockEntityData(ServerLevel level, BlockState state, BlockPos pos, ItemStack stack) {
		if (!state.hasBlockEntity()) {
			return;
		}
		BlockEntity blockEntity = level.getBlockEntity(pos);
		if (blockEntity == null) {
			return;
		}
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(blockEntity.problemPath(), LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, level.registryAccess());
			blockEntity.saveCustomOnly(output);
			blockEntity.removeComponentsFromTag(output);
			BlockItem.setBlockEntityData(stack, blockEntity.getType(), output);
			stack.applyComponents(blockEntity.collectComponents());
			// 带方块实体 NBT 的物品加一行紫色 +NBT 副标题
			ItemNbtMarker.markNbt(stack);
		} catch (Exception e) {
			LOGGER.debug("[{}] 读取方块实体数据失败", Reference.MOD_NAME, e);
		}
	}

	/** 附上方块状态属性。 */
	private static void attachBlockState(ItemStack stack, BlockState state) {
		BlockItemStateProperties properties = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
		for (Property<?> property : state.getProperties()) {
			properties = properties.with(property, state);
		}
		stack.set(DataComponents.BLOCK_STATE, properties);
	}

	/**
	 * 发放物品。
	 *
	 * <p>背包里已有完全相同的物品时直接切过去；否则只有创造模式（或服务端显式开启
	 * {@code giveInSurvival}）才真正发放。生存模式默认只切换到同类物品，
	 * 避免拾取变成免费的物品生成器。</p>
	 */
	private static boolean give(ServerPlayer player, PickRequest options, ItemStack stack) {
		Inventory inventory = player.getInventory();
		boolean generate = player.hasInfiniteMaterials() || PbpServerConfig.get().giveInSurvival;
		int slot = -1;
		int fallback = -1;
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
			if (HotbarPolicy.locked(options.locks(), i)) continue;
			ItemStack candidate = inventory.getItem(i);
			if (candidate.isEmpty() || candidate.getItem() != stack.getItem()) continue;
			if (ItemStack.isSameItemSameComponents(candidate, stack)) {
				slot = i;
				break;
			}
			if (fallback < 0) fallback = i;
		}
		if (!generate && slot < 0) slot = fallback;
		if (stack.isEmpty() || (slot < 0 && !generate)) {
			report(player, options, "unavailable");
			return false;
		}

		if (slot >= 0 && Inventory.isHotbarSlot(slot)) {
			inventory.setSelectedSlot(slot);
		} else if (options.locks() == 0) {
			if (slot >= 0) inventory.pickSlot(slot);
			else inventory.addAndPickItem(stack);
		} else {
			// 原版 pickSlot 会自己重选目标槽，存在锁定时必须显式交换。
			int target = HotbarPolicy.target(options.locks(), inventory.getSelectedSlot(),
					i -> inventory.getItem(i).isEmpty(), slot >= 0);
			if (target < 0) {
				report(player, options, "no_slot");
				return false;
			}
			ItemStack incoming = slot >= 0 ? inventory.getItem(slot) : stack;
			if (slot >= 0) inventory.setItem(slot, inventory.getItem(target));
			inventory.setItem(target, incoming);
			inventory.setSelectedSlot(target);
		}
		player.inventoryMenu.broadcastChanges();
		player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket(inventory.getSelectedSlot()));
		report(player, options, "picked", player.getMainHandItem().getHoverName());
		return true;
	}

	private static boolean withinDistance(ServerPlayer player, BlockPos pos, double range) {
		double dx = player.getX() - (pos.getX() + 0.5D);
		double dy = player.getY() - (pos.getY() + 0.5D);
		double dz = player.getZ() - (pos.getZ() + 0.5D);
		return dx * dx + dy * dy + dz * dz <= range * range;
	}

	private static String blockId(BlockState state) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		return id == null ? "minecraft:air" : id.toString();
	}

	private static String entityId(Entity entity) {
		Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
		return id == null ? "minecraft:pig" : id.toString();
	}

	private static void warn(ServerPlayer player, String key, Object... args) {
		player.sendSystemMessage(Component.translatable(key, args));
	}
}
