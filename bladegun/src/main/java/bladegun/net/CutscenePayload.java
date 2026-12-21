package bladegun.net;

import bladegun.BladeGun;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Server -> client: start/stop looking through the cutscene camera entity. */
public record CutscenePayload(int entityId, boolean start) implements CustomPayload {
    public static final CustomPayload.Id<CutscenePayload> ID =
            new CustomPayload.Id<>(Identifier.of(BladeGun.MOD_ID, "cutscene"));

    public static final PacketCodec<RegistryByteBuf, CutscenePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, CutscenePayload::entityId,
            PacketCodecs.BOOL, CutscenePayload::start,
            CutscenePayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
