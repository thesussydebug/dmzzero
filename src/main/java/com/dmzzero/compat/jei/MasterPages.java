package com.dmzzero.compat.jei;

import com.dmzzero.ZeroConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

final class MasterPages {
    private final MasterNpcs npcs;

    MasterPages(MasterNpcs npcs) {
        this.npcs = npcs;
    }

    Object source() {
        return List.of(Minecraft.getInstance().isEnforceUnicode(), book(new DmzSkillPrices()));
    }

    List<SkillEntry> skills() {
        return book(new DmzSkillPrices()).stream().flatMap(master -> master.offers().stream()).map(SkillEntry::of).distinct()
                .sorted(Comparator.comparing(skill -> skill.name().getString())).toList();
    }

    List<MasterPage> all() {
        DmzSkillPrices prices = new DmzSkillPrices();
        return book(prices).stream().sorted(Comparator.comparing(master -> npcs.name(master.master()).getString()))
                .flatMap(master -> pages(master, prices).stream()).toList();
    }

    private List<MasterOffers> book(DmzSkillPrices prices) {
        return ZeroConfig.CLIENT.jeiMasters.get() ? OfferBook.of(prices.lists(), npcs.masters(), prices) : List.of();
    }

    private List<MasterPage> pages(MasterOffers master, DmzSkillPrices prices) {
        Font font = Minecraft.getInstance().font;
        int count = master.offers().size();
        int markerWidth = MasterLayout.markerWidth(font.width(JeiText.page(count, count)));
        MasterTitle title = MasterTitle.of(font, npcs.name(master.master()), MasterLayout.titleWidth(markerWidth));
        MasterLayout layout = new MasterLayout(title.lines().size(), npcs.find(master.master()) != null);
        List<MasterRow> rows = master.offers().stream().map(offer -> row(font, offer, prices, layout)).toList();
        List<List<Integer>> pages = Paging.pages(rows.stream().map(MasterRow::height).toList(), MasterLayout.ROW_GAP, layout.space());
        return IntStream.range(0, pages.size()).mapToObj(page -> {
            List<FormattedCharSequence> marker = pages.size() == 1 ? List.of()
                    : JeiText.wrap(font, List.of(JeiText.page(page + 1, pages.size())), markerWidth, 1);
            return new MasterPage(master.master(), title, marker, layout, pages.get(page).stream().map(rows::get).toList());
        }).toList();
    }

    private static MasterRow row(Font font, SkillOffer offer, DmzSkillPrices prices, MasterLayout layout) {
        SkillEntry skill = SkillEntry.of(offer);
        List<Component> facts = new ArrayList<>();
        if (offer.priced()) facts.add(JeiText.cost(offer.cost()));
        if (offer.limited()) facts.add(prices.describeRaces(offer));
        List<Component> texts = new ArrayList<>(facts);
        texts.add(0, skill.name());
        return new MasterRow(skill, facts, JeiText.wrap(font, texts, layout.textWidth(), layout.maxLines()));
    }
}
