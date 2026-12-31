package ru.bix.maniac;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Short alerts under the combat panel. They are drawn one below another, so they never overlap. */
final class Toasts {
    record Toast(String text, ItemStack icon, boolean danger, long until) {
    }

    private static final List<Toast> LIST = new ArrayList<>();

    static void add(String text, Item icon, boolean danger) {
        add(text, new ItemStack(icon), danger);
    }

    static void add(String text, ItemStack icon, boolean danger) {
        LIST.removeIf(toast -> toast.text().equals(text));
        LIST.add(new Toast(text, icon.copy(), danger, System.currentTimeMillis() + 3000));
    }

    static List<Toast> visible() {
        long now = System.currentTimeMillis();
        LIST.removeIf(toast -> toast.until() < now);
        return LIST;
    }

    static void clear() {
        LIST.clear();
    }
}
