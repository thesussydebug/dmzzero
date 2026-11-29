package com.dmzzero.callout;

import com.dragonminez.common.stats.techniques.Techniques;
import net.minecraft.nbt.CompoundTag;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.regex.Pattern;

/** What a player wrote to shout for a technique instead of its name: cleaned, kept with their character, and previewed. */
public final class BattleCryMath {
    public static final int MAX_LENGTH = CalloutMath.MAX_LENGTH;
    /** DMZ builds an id from the maker's name and the technique's, up to 81 characters. */
    public static final int MAX_ID = 128;
    public static final int MAX_CRIES = Techniques.MAX_UNLOCKED_TECHNIQUES;
    // minecraft refuses a mod packet over 32767 bytes from a client
    static final int BATCH_BYTES = 30_000;
    private static final int MAX_LOGGED = 8;
    private static final String ROOT = "dmzzero";
    private static final String CRIES = "cries";
    private static final Pattern SPACES = Pattern.compile("[\\p{Z}\\p{Cc}]+");
    // what CalloutMath.clean leaves in: direction marks, zero-width and private characters, halves of a pair, blank letters
    private static final Pattern UNSEEN = Pattern.compile("[\\p{Cf}\\p{Cs}\\p{Co}\\p{Cn}\\u115F\\u1160\\u2800\\u3164\\uFFA0]");
    private static final Pattern VISIBLE = Pattern.compile("[\\p{L}\\p{N}\\p{P}\\p{S}]");

    private BattleCryMath() {
    }

    /** A technique's new cry, or an empty one to go back to its name. */
    public record Change(String id, String cry) {
    }

    /** A player's cries after a save, what it changed, and why the first refused change was refused (null when none was). */
    public record Saved(Map<String, String> cries, List<Change> changed, String refusal) {
        public String result() {
            if (!changed.isEmpty()) return "saved";
            return refusal == null ? "nothing" : refusal;
        }
    }

    /** A typed cry, safe to show to others. Null when there's nothing left to see. */
    public static String clean(String raw) {
        if (raw == null) return null;
        String s = CalloutMath.clean(UNSEEN.matcher(SPACES.matcher(raw).replaceAll(" ")).replaceAll(""));
        // a cut at the length limit can leave half a pair at the end
        if (s != null && Character.isHighSurrogate(s.charAt(s.length() - 1))) s = CalloutMath.clean(s.substring(0, s.length() - 1));
        return s != null && VISIBLE.matcher(s).find() ? s : null;
    }

    /** Whether a cleaned cry can be shouted. Clients translate a technique's lang key, so a cry typed as one is refused. */
    public static boolean shoutable(String clean) {
        return !CalloutMath.isNameKey(clean);
    }

    public static boolean validId(String id) {
        return id != null && !id.isEmpty() && id.length() <= MAX_ID;
    }

    /** One technique's cry, or null. A tampered one is cleaned like any other. */
    public static String cry(CompoundTag persisted, String id) {
        String clean = clean(persisted.getCompound(ROOT).getCompound(CRIES).getString(id));
        return clean != null && shoutable(clean) ? clean : null;
    }

    /** Every cry by technique id, in id order. */
    public static Map<String, String> read(CompoundTag persisted) {
        Map<String, String> out = new TreeMap<>();
        for (String id : persisted.getCompound(ROOT).getCompound(CRIES).getAllKeys()) {
            if (out.size() >= MAX_CRIES) break;
            String cry = validId(id) ? cry(persisted, id) : null;
            if (cry != null) out.put(id, cry);
        }
        return out;
    }

    public static void write(CompoundTag persisted, Map<String, String> cries) {
        CompoundTag tag = new CompoundTag();
        cries.forEach(tag::putString);
        CompoundTag root = persisted.getCompound(ROOT);
        if (tag.isEmpty()) root.remove(CRIES);
        else root.put(CRIES, tag);
        persisted.put(ROOT, root);
    }

    /**
     * Puts a player's changes into their cries. Cries of techniques they no longer have are dropped on the way, except those a
     * form lends and takes back.
     */
    public static Saved apply(Map<String, String> now, List<Change> changes, Predicate<String> unlocked, Predicate<String> lent) {
        Map<String, String> cries = new TreeMap<>(now);
        cries.keySet().removeIf(id -> !unlocked.test(id) && !lent.test(id));
        Map<String, String> changed = new LinkedHashMap<>();
        String refusal = null;
        for (Change c : changes) {
            String cry = clean(c.cry());
            String before = validId(c.id()) ? cries.get(c.id()) : null;
            String why = refusal(c.id(), cry, before, cries.size(), unlocked);
            if (why != null) {
                if (refusal == null) refusal = why;
                continue;
            }
            if (cry == null ? before == null : cry.equals(before)) continue;
            if (cry == null) cries.remove(c.id());
            else cries.put(c.id(), cry);
            changed.put(c.id(), cry == null ? "" : cry);
        }
        List<Change> out = new ArrayList<>();
        changed.forEach((id, cry) -> out.add(new Change(id, cry)));
        return new Saved(cries, out, refusal);
    }

    private static String refusal(String id, String cry, String before, int kept, Predicate<String> unlocked) {
        if (!validId(id) || !unlocked.test(id)) return "unknown";
        if (cry == null) return null;
        if (!shoutable(cry)) return "key";
        return before == null && kept >= MAX_CRIES ? "full" : null;
    }

    /** Changes split so that each part fits in one packet. */
    public static List<List<Change>> batches(List<Change> changes) {
        List<List<Change>> out = new ArrayList<>();
        int bytes = 0;
        for (Change c : changes) {
            int size = utf8(c.id()) + utf8(c.cry()) + 4;
            List<Change> last = out.isEmpty() ? null : out.get(out.size() - 1);
            if (last == null || bytes + size > BATCH_BYTES || last.size() >= MAX_CRIES) {
                last = new ArrayList<>();
                out.add(last);
                bytes = 0;
            }
            last.add(c);
            bytes += size;
        }
        return out;
    }

    private static int utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8).length;
    }

    /** What a save put in, for the server's log: the first few, then how many more. */
    public static String logLine(List<Change> changed) {
        List<String> parts = new ArrayList<>();
        for (Change c : changed.subList(0, Math.min(MAX_LOGGED, changed.size()))) {
            parts.add(idText(c.id()) + (c.cry().isEmpty() ? " reset" : " \"" + c.cry() + "\""));
        }
        int more = changed.size() - parts.size();
        return String.join(", ", parts) + (more > 0 ? " and " + more + " more" : "");
    }

    /** The cries as /dmzzero inspect lists them. */
    public static List<String> listed(CompoundTag persisted) {
        List<String> out = new ArrayList<>();
        read(persisted).forEach((id, cry) -> out.add(idText(id) + " \"" + cry + "\""));
        return out;
    }

    // an id comes from names players typed, so it's cleaned before a log or chat shows it
    private static String idText(String id) {
        String clean = clean(id);
        return clean == null ? "?" : clean;
    }

    /** What the callouts show for this text: a held ki attack's chant and finish, or the whole shout. Null with nothing to shout. */
    public static String preview(String text, boolean strike, String stack, boolean chant) {
        String clean = CalloutMath.clean(text);
        if (clean == null) return null;
        if (strike) return CalloutMath.shout(clean);
        List<String> beats = CalloutMath.beats(clean, stack);
        String started = chant ? CalloutMath.chant(beats, beats.size() - 1) : null;
        return started == null ? CalloutMath.whole(beats, clean) : started + " " + CalloutMath.finale(beats);
    }

    /** Equipped techniques in slot order (a slot below 0 is none), then the rest by name. */
    public static <T> List<T> ordered(List<T> all, ToIntFunction<T> slot, Function<T, String> name, Function<T, String> id) {
        List<T> out = new ArrayList<>(all);
        out.sort(Comparator.<T>comparingInt(t -> slot.applyAsInt(t) < 0 ? Integer.MAX_VALUE : slot.applyAsInt(t))
                .thenComparing(name, String.CASE_INSENSITIVE_ORDER).thenComparing(id));
        return out;
    }
}
