package com.dmzzero.twin;

import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.PredefinedTechniques;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record Combined(String shape, int layers, List<String> sources, List<KiAttackData> parts) {
    private static final String SHAPE = "Shape";
    private static final String LAYERS = "Layers";
    private static final String SOURCES = "Sources";
    private static final String PARTS = "Parts";

    public static int layers(Combined combined) {
        return combined == null ? 0 : combined.layers;
    }

    public static Combined learned(KiAttackData first, Combined inFirst, KiAttackData second, Combined inSecond) {
        String shape = inFirst != null ? inFirst.shape : PredefinedTechniques.isPredefinedTechniqueId(first.getId()) ? first.getId() : "";
        Set<String> sources = new LinkedHashSet<>(List.of(first.getId(), second.getId()));
        if (inFirst != null) sources.addAll(inFirst.sources);
        return joined(shape, sources, inFirst, second, inSecond);
    }

    public static Combined added(KiAttackData second, Combined inSecond) {
        return joined("", new LinkedHashSet<>(List.of(second.getId())), null, second, inSecond);
    }

    private static Combined joined(String shape, Set<String> sources, Combined inFirst, KiAttackData second, Combined inSecond) {
        List<KiAttackData> parts = new ArrayList<>(inFirst == null ? List.of() : inFirst.parts);
        parts.add(TwinRules.copy(second));
        if (inSecond != null) {
            parts.addAll(inSecond.parts);
            sources.addAll(inSecond.sources);
        }
        return new Combined(shape, TwinMath.layers(layers(inFirst), layers(inSecond)), List.copyOf(sources), List.copyOf(parts));
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString(SHAPE, shape);
        tag.putInt(LAYERS, layers);
        ListTag names = new ListTag();
        sources.forEach(id -> names.add(StringTag.valueOf(id)));
        tag.put(SOURCES, names);
        ListTag attacks = new ListTag();
        parts.forEach(part -> attacks.add(part.save()));
        tag.put(PARTS, attacks);
        return tag;
    }

    public static Combined load(CompoundTag tag) {
        List<KiAttackData> parts = new ArrayList<>();
        for (Tag part : tag.getList(PARTS, Tag.TAG_COMPOUND)) {
            KiAttackData attack = new KiAttackData();
            attack.load((CompoundTag) part);
            if (TwinRules.joins(attack)) parts.add(attack);
        }
        if (parts.isEmpty()) return null;
        List<String> sources = tag.getList(SOURCES, Tag.TAG_STRING).stream().map(Tag::getAsString).toList();
        return new Combined(tag.getString(SHAPE), Math.max(1, tag.getInt(LAYERS)), sources, List.copyOf(parts));
    }
}
