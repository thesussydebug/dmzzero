package com.dmzzero.compat.jei;

import java.util.ArrayList;
import java.util.List;

final class Paging {
    private Paging() {
    }

    static List<List<Integer>> pages(List<Integer> heights, int gap, int space) {
        List<List<Integer>> pages = new ArrayList<>();
        List<Integer> page = new ArrayList<>();
        int used = 0;
        for (int row = 0; row < heights.size(); row++) {
            int height = heights.get(row);
            if (!page.isEmpty() && used + gap + height > space) {
                pages.add(page);
                page = new ArrayList<>();
            }
            used = page.isEmpty() ? height : used + gap + height;
            page.add(row);
        }
        if (!page.isEmpty()) pages.add(page);
        return pages;
    }
}
