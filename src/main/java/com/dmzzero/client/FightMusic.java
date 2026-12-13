package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.music.FightTrack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class FightMusic {
    private static final int FADE_IN = 20;
    private static final int FADE_OUT = 40;
    private static final int RETRY_START_TICKS = 40;
    private static final int PREVIEW_SETTLE_TICKS = 6;
    private static boolean fighting;
    private static FightTrack setting;
    private static FightTrack track;
    private static Playing playing;
    private static FightTrack preview;
    private static int previewIn;
    private static int retryIn;

    private FightMusic() {
    }

    public static void fighting(boolean now) {
        if (now && !fighting) pick();
        fighting = now;
    }

    static void preview(FightTrack wanted) {
        preview = wanted;
        previewIn = PREVIEW_SETTLE_TICKS;
    }

    static void stopPreview() {
        if (preview == null) return;
        preview = null;
        if (!fighting) silence();
    }

    private static void pick() {
        setting = ZeroConfig.CLIENT.fightTrack.get();
        track = setting.pick(SoundInstance.createUnseededRandom()::nextInt);
    }

    private static boolean wanted() {
        return fighting && ZeroConfig.CLIENT.fightMusic.get() && !FaulconerScore.musicOn();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (retryIn > 0) retryIn--;
        if (preview != null && !fighting) {
            if (previewIn > 0 && --previewIn == 0) {
                silence();
                if (preview != FightTrack.RANDOM) play(mc, preview, 0);
            }
            return;
        }
        if (mc.isPaused()) return;
        if (playing != null && !mc.getSoundManager().isActive(playing)) playing = null;
        if (mc.level == null || !wanted()) {
            if (playing != null) playing.fading = true;
            return;
        }
        if (setting != ZeroConfig.CLIENT.fightTrack.get()) pick();
        if (playing != null && (playing.track != track || playing.fading)) silence();
        if (playing == null && retryIn == 0) play(mc, track, FADE_IN);
    }

    private static void play(Minecraft mc, FightTrack which, int fadeIn) {
        retryIn = RETRY_START_TICKS;
        mc.getMusicManager().stopPlaying();
        playing = new Playing(which, fadeIn);
        mc.getSoundManager().play(playing);
    }

    private static void silence() {
        if (playing != null) Minecraft.getInstance().getSoundManager().stop(playing);
        playing = null;
        retryIn = 0;
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (playing != null && sound != null && sound != playing && sound.getSource() == SoundSource.MUSIC
                && Minecraft.getInstance().getSoundManager().isActive(playing)) event.setSound(null);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        fighting = false;
        preview = null;
        silence();
    }

    public static boolean inFight() {
        return fighting;
    }

    public static FightTrack heard() {
        return playing != null && Minecraft.getInstance().getSoundManager().isActive(playing) ? playing.track : null;
    }

    public static float loudness() {
        return playing == null ? 0f : playing.loudness();
    }

    private static final class Playing extends AbstractTickableSoundInstance {
        final FightTrack track;
        boolean fading;
        private final float fadeIn;
        private float fade;

        Playing(FightTrack track, int fadeInTicks) {
            super(SoundEvent.createVariableRangeEvent(new ResourceLocation("dragonminez", track.sound())), SoundSource.MUSIC,
                    SoundInstance.createUnseededRandom());
            this.track = track;
            fadeIn = fadeInTicks > 0 ? 1f / fadeInTicks : 1f;
            fade = fadeInTicks > 0 ? 0f : 1f;
            looping = true;
            delay = 0;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = loudness();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            fade = fading ? fade - 1f / FADE_OUT : Math.min(1f, fade + fadeIn);
            if (fade <= 0f) stop();
            volume = loudness();
        }

        float loudness() {
            return Math.max(0f, fade) * ZeroConfig.CLIENT.fightMusicVolume.get().floatValue();
        }
    }
}
