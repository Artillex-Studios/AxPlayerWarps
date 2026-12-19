package com.artillexstudios.jiujiuwarps.category;

import com.artillexstudios.axapi.libs.boostedyaml.block.implementation.Section;
import com.artillexstudios.jiujiuwarps.JiuJiuWarp;
import com.artillexstudios.jiujiuwarps.warps.Warp;
import com.artillexstudios.jiujiuwarps.warps.WarpManager;

import java.util.LinkedHashMap;

import static com.artillexstudios.jiujiuwarps.JiuJiuWarp.CONFIG;

public class CategoryManager {
    private static volatile java.util.Map<String, Category> categories = java.util.Map.of();

    public static void reload() {


        JiuJiuWarp.getThreadedQueue().submit(() -> {
            LinkedHashMap<String, Category> loaded = new LinkedHashMap<>();
            if (CONFIG.getSection("categories") == null) return;
            for (String raw : CONFIG.getSection("categories").getRoutesAsStrings(false)) {
                Section section = CONFIG.getSection("categories." + raw);

                String name = section.getString("name");
                int id = JiuJiuWarp.getDatabase().getCategoryId(raw);

                Category category = new Category(id, raw, name, section);
                loaded.put(raw, category);
            }

            categories = java.util.Collections.unmodifiableMap(loaded);
            for (Warp warp : WarpManager.getWarps()) {
                Category curr = warp.getCategory();
                if (curr == null) continue;
                Category nw = categories.get(curr.raw());
                warp.setCategory(nw);
            }
        });
    }

    public static java.util.Map<String, Category> getCategories() {
        return categories;
    }
}
