package com.dmzzero.compat.jei;

import com.dragonminez.common.init.MainEntities;
import com.dragonminez.common.init.entities.MastersEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class MasterNpcs {
    private static final float FACING = 200f;
    private final Map<String, MastersEntity> npcs = new HashMap<>();
    private ClientLevel level;

    Set<String> masters() {
        return npcs().keySet();
    }

    MastersEntity find(String master) {
        return npcs().get(master);
    }

    Component name(String master) {
        MastersEntity npc = find(master);
        if (npc != null && I18n.exists(npc.getType().getDescriptionId())) return JeiText.plain(npc.getType().getDescription());
        for (String key : List.of("entity.dragonminez.master_" + master, "entity.dragonminez.questnpc." + master, "gui.dragonminez.lines." + master + ".name")) {
            if (I18n.exists(key)) return JeiText.plain(Component.translatable(key));
        }
        return Component.literal(Names.readable(master));
    }

    void forget() {
        npcs.clear();
        level = null;
    }

    private Map<String, MastersEntity> npcs() {
        ClientLevel now = Minecraft.getInstance().level;
        if (now != level) {
            forget();
            level = now;
            if (now != null) MainEntities.getMasterEntities().forEach(this::add);
        }
        return npcs;
    }

    private void add(RegistryObject<? extends EntityType<?>> type) {
        if (!(type.get().create(level) instanceof MastersEntity npc) || npc.getMasterName() == null) return;
        face(npc);
        npcs.putIfAbsent(npc.getMasterName().toLowerCase(Locale.ROOT), npc);
    }

    private static void face(MastersEntity npc) {
        npc.setYRot(FACING);
        npc.yRotO = FACING;
        npc.yBodyRot = FACING;
        npc.yBodyRotO = FACING;
        npc.yHeadRot = FACING;
        npc.yHeadRotO = FACING;
    }
}
