package com.dmzzero.command;

import com.dmzzero.ZeroConfig;
import com.dmzzero.status.StatusCommand;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public enum ZeroCommand {
    HELP("help", "help", false, "List the commands you can use, or how one works", "/dmzzero help [command]"),
    DUEL("duel", "duel", false, "Challenge someone to a duel, answer a challenge or see a record",
            "/dmzzero duel <player>", "/dmzzero duel accept|decline [player]", "/dmzzero duel on|off", "/dmzzero duel record [player]"),
    BATTLE("battle", "battle", false, "Open, join, start or leave a Null Realm battle, or see a record",
            "/dmzzero battle open|join|start|leave", "/dmzzero battle record [player]"),
    RIVAL("rival", "rival", false, "See your rival, forget them or call up their shadow",
            "/dmzzero rival", "/dmzzero rival clear", "/dmzzero rival shadow"),
    TECHNIQUES("techniques", "techniques", false, "Technique sets, and techniques written in books",
            "/dmzzero techniques", "/dmzzero techniques next", "/dmzzero techniques save|use|delete <name>",
            "/dmzzero techniques rename <name> <new>", "/dmzzero techniques write <technique>", "/dmzzero techniques learn"),
    TRAINING("training", "training", false, "Refight what you've beaten, in the Time Chamber",
            "/dmzzero training", "/dmzzero training list [search]", "/dmzzero training fight <count> <id>", "/dmzzero training clear"),
    SCOUTER("scouter", "scouter", false, "Mute or unmute someone's scouter talk and pings",
            "/dmzzero scouter mute|unmute <player>", "/dmzzero scouter muted"),
    SCOUTER_CHAT("sc", "scouterChat", false, "Talk to everyone wearing a scouter of your color", "/sc <message>"),
    DESTRUCTION("destruction", "destruction", false, "Whether your aura and transformations break things", "/dmzzero destruction [on|off]"),
    SENZU_STORE("senzustore", "senzuStore", false, "Whether senzu beans you pick up go into your Senzu Bag", "/dmzzero senzustore on|off"),
    TODAY("today", "today", false, "Your training diary for today", "/dmzzero today"),
    COOLDOWNS("cooldowns", "cooldowns", false, "What's on cooldown for you", "/dmzzero cooldowns"),
    GARDEN("garden", "garden", false, "What you have growing", "/dmzzero garden"),
    POTENTIAL("potential", "potential", false, "Your Potential", "/dmzzero potential"),
    CHAMBER("chamber", "chamber", false, "Your time left in the Time Chamber", "/dmzzero chamber"),
    MOON("moon", "moon", false, "Whether the moon is up, and when it comes back", "/dmzzero moon"),
    PATTERN("pattern", "pattern", false, "Pick the clothing patterns a dragon granted you", "/dmzzero pattern", "/dmzzero pattern pick <pattern>"),
    PUNCH_CHAMPION("pmchampion", "punchChampion", false, "The hardest hit on any Punch Machine", "/dmzzero pmchampion"),
    HEAL("heal", "heal", false, "How many broken blocks here are waiting to heal", "/dmzzero heal"),
    STATUS("status", null, true, "Version, players online, settings and tick time",
            "/dmzzero status [settings|ticks]"),
    INSPECT("inspect", "inspect", true, "Everything DMZ Zero keeps on a player", "/dmzzero inspect <player>"),
    BACKUP("backup", "backup", true, "List, take or restore a player's character backups",
            "/dmzzero backup list|now <player>", "/dmzzero backup restore <player> <number>"),
    EXPORT("export", "export", true, "Save a player's character and DMZ Zero data to a file", "/dmzzero export <player>"),
    IMPORT("import", "import", true, "Load an exported file onto a player, with a copy of them saved first",
            "/dmzzero import <player> <file> [confirm]"),
    RESET("reset", "reset", true, "Reset part of a player's DMZ Zero data, with a copy saved first",
            "/dmzzero reset <player> potential|rival|records|diary|chamber|all [confirm]"),
    HEAL_OPS("heal", "healOps", true, "Heal now, forget damage, or see who broke what",
            "/dmzzero heal now|forget|wish", "/dmzzero heal who|show [radius]", "/dmzzero heal player <player>"),
    RIVAL_OTHERS("rival", "rivalOthers", true, "See or clear a player's rival", "/dmzzero rival <player> [clear]"),
    TODAY_OTHERS("today", "todayOthers", true, "A player's training diary for today", "/dmzzero today <player>"),
    GARDEN_OTHERS("garden", "gardenOthers", true, "What a player has growing, online or not", "/dmzzero garden <player>"),
    POTENTIAL_OTHERS("potential", "potentialOthers", true, "See or set a player's Potential, or grant its wish",
            "/dmzzero potential <player> [set <value>]", "/dmzzero potential wish"),
    CHAMBER_OPS("chamber", "chamberOps", true, "See, reset or add to a player's Time Chamber days, or grant its wish",
            "/dmzzero chamber <player> [reset|add <days>]", "/dmzzero chamber wish"),
    MOON_OPS("moon", "moonOps", true, "Destroy or bring back the moon, or grant its wish", "/dmzzero moon destroy|restore|wish"),
    PATTERN_WISH("pattern", "patternWish", true, "Grant the clothing pattern wish", "/dmzzero pattern wish"),
    DEBUG("debug", "debug", true, "Write a debug report file to attach to a bug report", "/dmzzero debug report");

    public static final int OPS = 2;
    public static final int MOST = 4;
    private static final Map<ZeroCommand, Integer> TEST_LEVELS = new EnumMap<>(ZeroCommand.class);

    private final String literal;
    private final String key;
    private final boolean ops;
    private final String summary;
    private final List<String> usages;

    ZeroCommand(String literal, String key, boolean ops, String summary, String... usages) {
        this.literal = literal;
        this.key = key;
        this.ops = ops;
        this.summary = summary;
        this.usages = List.of(usages);
    }

    public String literal() {
        return literal;
    }

    public String key() {
        return key;
    }

    public boolean ops() {
        return ops;
    }

    public String summary() {
        return summary;
    }

    public List<String> usages() {
        return usages;
    }

    public boolean configured() {
        return key != null;
    }

    public String helpKey() {
        return key != null ? key : literal;
    }

    public int minLevel() {
        return ops ? OPS : 0;
    }

    public int level() {
        Integer test = TEST_LEVELS.get(this);
        if (test != null) return test;
        if (this == STATUS) return StatusCommand.permission();
        return ZeroConfig.SERVER.commandLevels.get(this).get();
    }

    public boolean allowed(CommandSourceStack src) {
        return src.hasPermission(level());
    }

    private boolean anyAllowed(CommandSourceStack src) {
        for (ZeroCommand c : values()) if (c.literal.equals(literal) && c.allowed(src)) return true;
        return false;
    }

    public LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal(literal).requires(this::anyAllowed);
    }

    public static LiteralArgumentBuilder<CommandSourceStack> root() {
        return Commands.literal("dmzzero");
    }

    public static void setTestLevel(ZeroCommand command, Integer level) {
        if (level == null) TEST_LEVELS.remove(command);
        else TEST_LEVELS.put(command, level);
    }

    public static void clearTestLevels() {
        TEST_LEVELS.clear();
    }
}
