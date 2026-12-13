package com.dmzzero.network;

import com.dmzzero.DMZZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ZeroNetwork {
    private static final String PROTOCOL = "17";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DMZZero.MOD_ID, "main"),
            () -> PROTOCOL,
            NetworkRegistry.acceptMissingOr(PROTOCOL),
            NetworkRegistry.acceptMissingOr(PROTOCOL));

    private ZeroNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(PotentialSyncS2C.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PotentialSyncS2C::encode)
                .decoder(PotentialSyncS2C::decode)
                .consumerMainThread(PotentialSyncS2C::handle)
                .add();
        CHANNEL.messageBuilder(ImpactPulseS2C.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ImpactPulseS2C::encode)
                .decoder(ImpactPulseS2C::decode)
                .consumerMainThread(ImpactPulseS2C::handle)
                .add();
        CHANNEL.messageBuilder(PowerSenseS2C.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PowerSenseS2C::encode)
                .decoder(PowerSenseS2C::decode)
                .consumerMainThread(PowerSenseS2C::handle)
                .add();
        CHANNEL.messageBuilder(TitleCardS2C.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TitleCardS2C::encode)
                .decoder(TitleCardS2C::decode)
                .consumerMainThread(TitleCardS2C::handle)
                .add();
        CHANNEL.messageBuilder(KiTossC2S.class, 4, NetworkDirection.PLAY_TO_SERVER)
                .encoder(KiTossC2S::encode)
                .decoder(KiTossC2S::decode)
                .consumerNetworkThread(KiTossC2S::handle)
                .add();
        CHANNEL.messageBuilder(ChamberStateS2C.class, 5, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ChamberStateS2C::encode)
                .decoder(ChamberStateS2C::decode)
                .consumerNetworkThread(ChamberStateS2C::handle)
                .add();
        CHANNEL.messageBuilder(ScouterPingC2S.class, 6, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ScouterPingC2S::encode)
                .decoder(ScouterPingC2S::decode)
                .consumerNetworkThread(ScouterPingC2S::handle)
                .add();
        CHANNEL.messageBuilder(ScouterPingS2C.class, 7, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ScouterPingS2C::encode)
                .decoder(ScouterPingS2C::decode)
                .consumerMainThread(ScouterPingS2C::handle)
                .add();
        CHANNEL.messageBuilder(MoonS2C.class, 8, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MoonS2C::encode)
                .decoder(MoonS2C::decode)
                .consumerMainThread(MoonS2C::handle)
                .add();
        CHANNEL.messageBuilder(BeamCancelC2S.class, 9, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BeamCancelC2S::encode)
                .decoder(BeamCancelC2S::decode)
                .consumerNetworkThread(BeamCancelC2S::handle)
                .add();
        CHANNEL.messageBuilder(KamiWatchS2C.class, 10, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KamiWatchS2C::encode)
                .decoder(KamiWatchS2C::decode)
                .consumerMainThread(KamiWatchS2C::handle)
                .add();
        CHANNEL.messageBuilder(ServerSettingsS2C.class, 11, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ServerSettingsS2C::encode)
                .decoder(ServerSettingsS2C::decode)
                .consumerNetworkThread(ServerSettingsS2C::handle)
                .add();
        CHANNEL.messageBuilder(CalloutS2C.class, 12, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CalloutS2C::encode)
                .decoder(CalloutS2C::decode)
                .consumerMainThread(CalloutS2C::handle)
                .add();
        CHANNEL.messageBuilder(SpellC2S.class, 13, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SpellC2S::encode)
                .decoder(SpellC2S::decode)
                .consumerNetworkThread(SpellC2S::handle)
                .add();
        CHANNEL.messageBuilder(TrainingMenuS2C.class, 14, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TrainingMenuS2C::encode)
                .decoder(TrainingMenuS2C::decode)
                .consumerMainThread(TrainingMenuS2C::handle)
                .add();
        CHANNEL.messageBuilder(KiOverchargeS2C.class, 15, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KiOverchargeS2C::encode)
                .decoder(KiOverchargeS2C::decode)
                .consumerMainThread(KiOverchargeS2C::handle)
                .add();
        CHANNEL.messageBuilder(FightMusicS2C.class, 16, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FightMusicS2C::encode)
                .decoder(FightMusicS2C::decode)
                .consumerMainThread(FightMusicS2C::handle)
                .add();
        CHANNEL.messageBuilder(BattleCryC2S.class, 17, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BattleCryC2S::encode)
                .decoder(BattleCryC2S::decode)
                .consumerNetworkThread(BattleCryC2S::handle)
                .add();
        CHANNEL.messageBuilder(BattleCriesS2C.class, 18, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BattleCriesS2C::encode)
                .decoder(BattleCriesS2C::decode)
                .consumerMainThread(BattleCriesS2C::handle)
                .add();
        CHANNEL.messageBuilder(ChamberClockS2C.class, 19, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ChamberClockS2C::encode)
                .decoder(ChamberClockS2C::decode)
                .consumerNetworkThread(ChamberClockS2C::handle)
                .add();
        CHANNEL.messageBuilder(SenzuBushInfoC2S.class, 20, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SenzuBushInfoC2S::encode)
                .decoder(SenzuBushInfoC2S::decode)
                .consumerNetworkThread(SenzuBushInfoC2S::handle)
                .add();
        CHANNEL.messageBuilder(SenzuBushInfoS2C.class, 21, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SenzuBushInfoS2C::encode)
                .decoder(SenzuBushInfoS2C::decode)
                .consumerMainThread(SenzuBushInfoS2C::handle)
                .add();
        CHANNEL.messageBuilder(PatternMenuS2C.class, 22, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PatternMenuS2C::encode)
                .decoder(PatternMenuS2C::decode)
                .consumerMainThread(PatternMenuS2C::handle)
                .add();
        CHANNEL.messageBuilder(PatternPickC2S.class, 23, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PatternPickC2S::encode)
                .decoder(PatternPickC2S::decode)
                .consumerNetworkThread(PatternPickC2S::handle)
                .add();
        CHANNEL.messageBuilder(HealShowS2C.class, 24, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(HealShowS2C::encode)
                .decoder(HealShowS2C::decode)
                .consumerMainThread(HealShowS2C::handle)
                .add();
        CHANNEL.messageBuilder(KiFlashS2C.class, 25, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KiFlashS2C::encode)
                .decoder(KiFlashS2C::decode)
                .consumerMainThread(KiFlashS2C::handle)
                .add();
        CHANNEL.messageBuilder(TechniqueSetC2S.class, 26, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TechniqueSetC2S::encode)
                .decoder(TechniqueSetC2S::decode)
                .consumerNetworkThread(TechniqueSetC2S::handle)
                .add();
        CHANNEL.messageBuilder(TechniqueSetsS2C.class, 27, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TechniqueSetsS2C::encode)
                .decoder(TechniqueSetsS2C::decode)
                .consumerMainThread(TechniqueSetsS2C::handle)
                .add();
        CHANNEL.messageBuilder(PartyPotentialC2S.class, 28, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PartyPotentialC2S::encode)
                .decoder(PartyPotentialC2S::decode)
                .consumerNetworkThread(PartyPotentialC2S::handle)
                .add();
        CHANNEL.messageBuilder(PartyPotentialS2C.class, 29, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PartyPotentialS2C::encode)
                .decoder(PartyPotentialS2C::decode)
                .consumerMainThread(PartyPotentialS2C::handle)
                .add();
        CHANNEL.messageBuilder(BallReadingS2C.class, 30, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BallReadingS2C::encode)
                .decoder(BallReadingS2C::decode)
                .consumerMainThread(BallReadingS2C::handle)
                .add();
        CHANNEL.messageBuilder(ClashReadingS2C.class, 31, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClashReadingS2C::encode)
                .decoder(ClashReadingS2C::decode)
                .consumerMainThread(ClashReadingS2C::handle)
                .add();
        CHANNEL.messageBuilder(MoonSpotS2C.class, 32, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MoonSpotS2C::encode)
                .decoder(MoonSpotS2C::decode)
                .consumerMainThread(MoonSpotS2C::handle)
                .add();
    }

    public static String protocol() {
        return PROTOCOL;
    }

    public static boolean reachable(ServerPlayer player) {
        return !(player instanceof FakePlayer) && player.connection != null && CHANNEL.isRemotePresent(player.connection.connection);
    }

    public static void send(ServerPlayer player, Object message) {
        if (reachable(player)) CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static void sendPotential(ServerPlayer player, int potential) {
        send(player, new PotentialSyncS2C(potential));
    }

    public static void sendAround(ServerLevel level, Vec3 at, double range, Object message) {
        double r2 = range * range;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) <= r2) send(player, message);
        }
    }
}
