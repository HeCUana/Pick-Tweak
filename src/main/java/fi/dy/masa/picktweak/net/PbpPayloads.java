package fi.dy.masa.picktweak.net;

import fi.dy.masa.picktweak.Reference;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * PBP 的客户端 -> 服务端数据包。
 *
 * <p>服务端安装了本模组时，客户端的拾取请求会走这里，由服务端权威地计算并发放物品；
 * 服务端没装时客户端会自动回退到原版拾取流程。</p>
 *
 * <p>通道 ID 使用 {@code picktweak} 命名空间，注册集中在 {@link PbpServerNetworking}。
 * record 的字段与构造器由客户端直接 new，保持稳定。</p>
 */
public final class PbpPayloads {

	public static final Identifier PICK_BLOCK_ID = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "pick_block");
	public static final Identifier PICK_ENTITY_ID = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "pick_entity");
	public static final Identifier PICK_FRAME_ITEM_ID = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "pick_frame_item");
	public static final Identifier GIVE_TOOL_ID = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "give_tool");
	public static final Identifier PICK_CELESTIAL_ID = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "pick_celestial");
	public static final Identifier RELOAD_ID = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "reload");

	/** 独立通道，旧版数据包仍沿用原编码。偏好仅对本次请求生效。 */
	public record PickRequest(int locks, boolean heads, boolean feedback, CustomPacketPayload action)
			implements CustomPacketPayload {
		public static final Type<PickRequest> TYPE = new Type<>(
				Identifier.fromNamespaceAndPath(Reference.MOD_ID, "pick_request_v2"));
		public static final StreamCodec<RegistryFriendlyByteBuf, PickRequest> CODEC =
				StreamCodec.of(PickRequest::encode, PickRequest::decode);

		@Override
		public Type<PickRequest> type() { return TYPE; }

		private static void encode(RegistryFriendlyByteBuf buf, PickRequest request) {
			buf.writeVarInt(request.locks & 511);
			buf.writeBoolean(request.heads);
			buf.writeBoolean(request.feedback);
			switch (request.action) {
				case PickBlock p -> { buf.writeByte(0); PickBlock.CODEC.encode(buf, p); }
				case PickEntity p -> { buf.writeByte(1); PickEntity.CODEC.encode(buf, p); }
				case PickFrameItem p -> { buf.writeByte(2); PickFrameItem.CODEC.encode(buf, p); }
				case PickCelestial p -> { buf.writeByte(3); PickCelestial.CODEC.encode(buf, p); }
				case GiveTool p -> { buf.writeByte(4); GiveTool.CODEC.encode(buf, p); }
				default -> throw new IllegalArgumentException("Unsupported pick action");
			}
		}

		private static PickRequest decode(RegistryFriendlyByteBuf buf) {
			int locks = buf.readVarInt() & 511;
			boolean heads = buf.readBoolean();
			boolean feedback = buf.readBoolean();
			return new PickRequest(locks, heads, feedback, switch (buf.readUnsignedByte()) {
				case 0 -> PickBlock.CODEC.decode(buf);
				case 1 -> PickEntity.CODEC.decode(buf);
				case 2 -> PickFrameItem.CODEC.decode(buf);
				case 3 -> PickCelestial.CODEC.decode(buf);
				case 4 -> GiveTool.CODEC.decode(buf);
				default -> throw new IllegalArgumentException("Unknown pick action");
			});
		}
	}

	/** 拾取方块。 */
	public record PickBlock(BlockPos pos, boolean includeData, boolean includeState, boolean pickFluids) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<PickBlock> TYPE = new CustomPacketPayload.Type<>(PICK_BLOCK_ID);
		public static final StreamCodec<RegistryFriendlyByteBuf, PickBlock> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, PickBlock::pos,
				ByteBufCodecs.BOOL, PickBlock::includeData,
				ByteBufCodecs.BOOL, PickBlock::includeState,
				ByteBufCodecs.BOOL, PickBlock::pickFluids,
				PickBlock::new);

		@Override
		public CustomPacketPayload.Type<PickBlock> type() {
			return TYPE;
		}
	}

	/** 拾取实体。 */
	public record PickEntity(int entityId, boolean includeData) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<PickEntity> TYPE = new CustomPacketPayload.Type<>(PICK_ENTITY_ID);
		public static final StreamCodec<RegistryFriendlyByteBuf, PickEntity> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, PickEntity::entityId,
				ByteBufCodecs.BOOL, PickEntity::includeData,
				PickEntity::new);

		@Override
		public CustomPacketPayload.Type<PickEntity> type() {
			return TYPE;
		}
	}

	/** 拾取物品展示框里显示的物品（includeNbt 为 true 时保留完整 NBT / 组件）。 */
	public record PickFrameItem(int entityId, boolean includeNbt) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<PickFrameItem> TYPE = new CustomPacketPayload.Type<>(PICK_FRAME_ITEM_ID);
		public static final StreamCodec<RegistryFriendlyByteBuf, PickFrameItem> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, PickFrameItem::entityId,
				ByteBufCodecs.BOOL, PickFrameItem::includeNbt,
				PickFrameItem::new);

		@Override
		public CustomPacketPayload.Type<PickFrameItem> type() {
			return TYPE;
		}
	}

	/** 请求服务端发放一件带附魔的工具 / 武器（请求内容为 JSON 字符串）。 */
	public record GiveTool(String request) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<GiveTool> TYPE = new CustomPacketPayload.Type<>(GIVE_TOOL_ID);
		public static final StreamCodec<RegistryFriendlyByteBuf, GiveTool> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, GiveTool::request,
				GiveTool::new);

		@Override
		public CustomPacketPayload.Type<GiveTool> type() {
			return TYPE;
		}
	}

	/** 拾取太阳 / 月亮。 */
	public record PickCelestial(String kind) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<PickCelestial> TYPE = new CustomPacketPayload.Type<>(PICK_CELESTIAL_ID);
		public static final StreamCodec<RegistryFriendlyByteBuf, PickCelestial> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, PickCelestial::kind,
				PickCelestial::new);

		@Override
		public CustomPacketPayload.Type<PickCelestial> type() {
			return TYPE;
		}
	}

	/** 请求服务端重新载入自定义映射。 */
	public record Reload() implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Reload> TYPE = new CustomPacketPayload.Type<>(RELOAD_ID);
		public static final StreamCodec<RegistryFriendlyByteBuf, Reload> CODEC = StreamCodec.unit(new Reload());

		@Override
		public CustomPacketPayload.Type<Reload> type() {
			return TYPE;
		}
	}

	private PbpPayloads() {
	}
}
