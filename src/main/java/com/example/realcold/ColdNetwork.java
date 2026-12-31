package com.example.realcold;

import com.example.realcold.client.ClientColdState;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Сервер считает, клиент показывает: раз в 10 тиков игроку уходит его состояние. */
public final class ColdNetwork {
    private static final String VERSION = "2"; // 2: добавлено обморожение зон
    private static final int ZONES = ColdModel.Zone.values().length;
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(RealCold.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    /** Состояние для HUD: общий холод, защита, тепло рядом, обморожение и стадия каждой зоны. */
    public record State(float cold, float protection, boolean nearHeat, float[] frost, byte[] stage) { }

    private ColdNetwork() { }

    public static void register() {
        CHANNEL.messageBuilder(State.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ColdNetwork::write)
                .decoder(ColdNetwork::read)
                .consumerMainThread(ColdNetwork::handle)
                .add();
    }

    public static void send(ServerPlayer player, ColdCapability.Data data, boolean nearHeat) {
        float[] frost = new float[ZONES];
        byte[] stage = new byte[ZONES];
        for (int i = 0; i < ZONES; i++) {
            frost[i] = (float) data.frost[i];
            stage[i] = (byte) data.frostStage[i];
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new State((float) data.cold, (float) data.protection, nearHeat, frost, stage));
    }

    private static void write(State state, FriendlyByteBuf buffer) {
        buffer.writeFloat(state.cold());
        buffer.writeFloat(state.protection());
        buffer.writeBoolean(state.nearHeat());
        for (int i = 0; i < ZONES; i++) {
            buffer.writeFloat(state.frost()[i]);
            buffer.writeByte(state.stage()[i]);
        }
    }

    private static State read(FriendlyByteBuf buffer) {
        float cold = buffer.readFloat();
        float protection = buffer.readFloat();
        boolean nearHeat = buffer.readBoolean();
        float[] frost = new float[ZONES];
        byte[] stage = new byte[ZONES];
        for (int i = 0; i < ZONES; i++) {
            frost[i] = buffer.readFloat();
            stage[i] = buffer.readByte();
        }
        return new State(cold, protection, nearHeat, frost, stage);
    }

    private static void handle(State state, Supplier<NetworkEvent.Context> context) {
        ClientColdState.receive(state.cold(), state.protection(), state.nearHeat(), state.frost(), state.stage());
    }
}
