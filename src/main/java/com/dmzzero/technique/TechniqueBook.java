package com.dmzzero.technique;

import com.dragonminez.common.stats.techniques.KiAttackData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.LecternMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class TechniqueBook {
    public static final String LEARN = "/dmzzero techniques learn";
    private static final String CODE = "dmzzero_technique";
    private static final String B = "book.dmzzero.technique.";
    private static final int MAX_TITLE = 32;

    private TechniqueBook() {
    }

    public static KiAttackData read(String code) {
        KiAttackData technique = KiAttackData.importFromCode(code);
        if (technique != null) technique.calculateDerivedValues();
        return technique;
    }

    public static ItemStack of(KiAttackData technique, String code, String writer, int price) {
        String name = TechniqueBookMath.shown(technique.getName(), technique.getId());
        ListTag pages = new ListTag();
        pages.add(StringTag.valueOf(Component.Serializer.toJson(page(technique, name, price))));
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", name.length() > MAX_TITLE ? name.substring(0, MAX_TITLE) : name);
        tag.putString("author", writer);
        tag.put("pages", pages);
        tag.putString(CODE, code);
        return book;
    }

    public static boolean isBlank(ItemStack quill) {
        CompoundTag tag = quill.getTag();
        if (tag == null) return true;
        for (Tag page : tag.getList("pages", Tag.TAG_STRING)) if (!page.getAsString().isBlank()) return false;
        return true;
    }

    public static String codeFrom(ServerPlayer reader) {
        if (reader.containerMenu instanceof LecternMenu lectern) return code(lectern.getBook());
        String held = code(reader.getItemInHand(InteractionHand.MAIN_HAND));
        return held != null ? held : code(reader.getItemInHand(InteractionHand.OFF_HAND));
    }

    private static String code(ItemStack book) {
        CompoundTag tag = book.is(Items.WRITTEN_BOOK) ? book.getTag() : null;
        return tag != null && tag.contains(CODE, Tag.TAG_STRING) ? tag.getString(CODE) : null;
    }

    private static Component page(KiAttackData technique, String name, int price) {
        MutableComponent page = Component.empty().append(Component.literal(name).withStyle(ChatFormatting.BOLD));
        String author = TechniqueBookMath.shown(technique.getAuthor(), "");
        if (!author.isEmpty()) page.append("\n").append(text("author", "by %s", author).withStyle(ChatFormatting.DARK_GRAY));
        page.append("\n\n").append(text("kind", "Type: %s", TechniqueKinds.name(technique)));
        page.append("\n").append(text("price", "Costs %s TP", String.format("%,d", price)));
        return page.append("\n\n").append(text("learn", "[Learn this technique]").withStyle(style -> style
                .withColor(ChatFormatting.DARK_BLUE).withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, LEARN))));
    }

    private static MutableComponent text(String key, String english, Object... args) {
        return Component.translatableWithFallback(B + key, english, args);
    }
}
