package com.dmzzero.diary;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.impact.FirstMoment;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Character;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class FormTimes {
    private static final String ROOT = "dmzzero";
    private static final String KEY = "formTime";
    private static final String STACK = "stack:";

    private FormTimes() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % SharedConstants.TICKS_PER_SECOND != 0) return;
        if (!ZeroConfig.SERVER.diary.get()) return;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return;
        List<String> forms = active(data.getCharacter());
        if (forms.isEmpty()) return;
        add(p, Diaries.today(), forms, 1);
    }

    public static void add(Player player, long day, List<String> forms, long seconds) {
        FormTime time = load(player);
        for (String form : forms) time.add(day, form, seconds);
        save(player, time);
    }

    static List<String> active(Character c) {
        List<String> out = new ArrayList<>(2);
        if (c.hasActiveForm() && !"base".equalsIgnoreCase(c.getActiveForm())) out.add(c.getActiveFormGroup() + "." + c.getActiveForm());
        if (c.hasActiveStackForm()) out.add(STACK + c.getActiveStackFormGroup() + "." + c.getActiveStackForm());
        return out;
    }

    public static List<Component> lines(ServerPlayer player) {
        FormTime time = load(player);
        time.roll(Diaries.today());
        List<String> forms = time.forms();
        if (forms.isEmpty()) return List.of();
        String race = StatsProvider.get(StatsCapability.INSTANCE, player).map(d -> d.getCharacter().getRaceName()).orElse("");
        Map<String, Long> today = time.today(), yesterday = time.yesterday();
        List<Component> out = new ArrayList<>();
        out.add(Component.translatableWithFallback("command.dmzzero.today.forms", "Time in forms today:"));
        for (String form : forms) {
            out.add(Component.translatableWithFallback("command.dmzzero.today.form_line", "  %s: %s (yesterday %s)", name(race, form),
                    length(today.getOrDefault(form, 0L)), length(yesterday.getOrDefault(form, 0L))));
        }
        return out;
    }

    private static Component name(String race, String key) {
        boolean stack = key.startsWith(STACK);
        String rest = stack ? key.substring(STACK.length()) : key;
        int dot = rest.indexOf('.');
        String group = dot < 0 ? "" : rest.substring(0, dot), form = dot < 0 ? rest : rest.substring(dot + 1);
        return FirstMoment.formName(race, group, form, stack);
    }

    static Component length(long seconds) {
        long[] hm = FormTime.hoursMinutes(seconds);
        if (hm[0] > 0) return Component.translatableWithFallback("time.dmzzero.hours_minutes", "%s h %s min", hm[0], hm[1]);
        if (hm[1] == 0 && seconds > 0) return Component.translatableWithFallback("time.dmzzero.under_minute", "under a minute");
        return Component.translatableWithFallback("time.dmzzero.minutes", "%s min", hm[1]);
    }

    public static FormTime load(Player player) {
        CompoundTag tag = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getCompound(KEY);
        return new FormTime(tag.getLong("day"), seconds(tag.getCompound("today")), seconds(tag.getCompound("yesterday")));
    }

    private static Map<String, Long> seconds(CompoundTag tag) {
        Map<String, Long> out = new LinkedHashMap<>();
        for (String form : tag.getAllKeys()) out.put(form, tag.getLong(form));
        return out;
    }

    private static CompoundTag tag(Map<String, Long> seconds) {
        CompoundTag tag = new CompoundTag();
        seconds.forEach(tag::putLong);
        return tag;
    }

    private static void save(Player player, FormTime time) {
        CompoundTag stored = new CompoundTag();
        stored.putLong("day", time.day());
        stored.put("today", tag(time.today()));
        stored.put("yesterday", tag(time.yesterday()));
        CompoundTag data = player.getPersistentData();
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = persisted.getCompound(ROOT);
        root.put(KEY, stored);
        persisted.put(ROOT, root);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public static void clear(Player player) {
        CompoundTag data = player.getPersistentData();
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = persisted.getCompound(ROOT);
        root.remove(KEY);
        persisted.put(ROOT, root);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
    }
}
