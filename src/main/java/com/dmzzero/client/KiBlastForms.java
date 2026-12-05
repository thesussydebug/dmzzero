package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import com.dmzzero.blast.BlastStyle;
import com.dmzzero.impact.FirstMoment;
import com.dmzzero.settings.LineFile;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Character;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class KiBlastForms {
    private static final String FILE = "dmzzero/ki-blast-forms.txt";

    private static Map<String, BlastStyle> forms;

    private KiBlastForms() {
    }

    public static BlastStyle main() {
        return new BlastStyle(ZeroConfig.CLIENT.kiBlastTap.get(), ZeroConfig.CLIENT.kiBlastHold.get(), ZeroConfig.CLIENT.kiBlastOwnColors.get(),
                ZeroConfig.CLIENT.kiBlastInside.get(), ZeroConfig.CLIENT.kiBlastEdge.get());
    }

    public static BlastStyle current() {
        String form = currentForm();
        return form == null ? main() : of(form).orElseGet(KiBlastForms::main);
    }

    @Nullable
    public static String currentForm() {
        StatsData stats = KiBlastKeys.stats();
        if (stats == null) return null;
        Character c = stats.getCharacter();
        if (!c.hasActiveForm() || "base".equalsIgnoreCase(c.getActiveForm())) return null;
        return c.getActiveFormGroup() + "." + c.getActiveForm();
    }

    public static Component currentFormName() {
        StatsData stats = KiBlastKeys.stats();
        if (stats == null) return Component.empty();
        Character c = stats.getCharacter();
        return FirstMoment.formName(c.getRaceName(), c.getActiveFormGroup(), c.getActiveForm(), false);
    }

    public static Optional<BlastStyle> of(String form) {
        return Optional.ofNullable(forms().get(form));
    }

    public static void put(String form, BlastStyle style) {
        forms().put(form, style);
        LineFile.write(FILE, BlastStyle.writeForms(forms()));
    }

    public static void remove(String form) {
        if (forms().remove(form) != null) LineFile.write(FILE, BlastStyle.writeForms(forms()));
    }

    public static boolean hasAny() {
        return !forms().isEmpty();
    }

    public static void clearAll() {
        if (forms().isEmpty()) return;
        forms().clear();
        LineFile.write(FILE, List.of());
    }

    private static Map<String, BlastStyle> forms() {
        if (forms == null) forms = BlastStyle.readForms(LineFile.read(FILE));
        return forms;
    }
}
