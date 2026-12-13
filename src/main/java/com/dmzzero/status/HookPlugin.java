package com.dmzzero.status;

import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class HookPlugin implements IMixinConfigPlugin {
    private static final Logger LOG = LoggerFactory.getLogger("dmzzero");
    private static final Set<String> INJECTORS = Set.of(
            "Lorg/spongepowered/asm/mixin/injection/Inject;",
            "Lorg/spongepowered/asm/mixin/injection/Redirect;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyArg;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;");
    private static final String SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";
    private static final List<String> MISSED = new ArrayList<>();
    private static int hooks;
    private static int bound;
    private static int applied;
    private static int required;
    private static int optional;

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (OptionalMods.missing(targetClassName, HookPlugin::installed)) return false;
        return OptionalMods.owner(targetClassName) == null || shadowsFound(targetClassName, mixinClassName);
    }

    private static boolean shadowsFound(String targetClassName, String mixinClassName) {
        ClassNode mixin;
        List<String> gone;
        try {
            mixin = node(mixinClassName);
            gone = unshadowed(node(targetClassName), mixin);
        } catch (ClassNotFoundException | IOException e) {
            return true;
        } catch (RuntimeException e) {
            LOG.warn("DMZ Zero couldn't compare {} with {}, so it applies as before.", mixinClassName, targetClassName, e);
            return true;
        }
        if (gone.isEmpty()) return true;
        String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        synchronized (HookPlugin.class) {
            for (MethodNode m : mixin.methods) if (injector(m) != null) MISSED.add(simple + "." + m.name);
        }
        LOG.warn("DMZ Zero skips {}: this version of {} has no {} in {}, so that part of the feature does nothing.",
                simple, OptionalMods.owner(targetClassName), String.join(", ", gone), targetClassName);
        return false;
    }

    static ClassNode node(String className) throws ClassNotFoundException, IOException {
        return MixinService.getService().getBytecodeProvider().getClassNode(className.replace('.', '/'));
    }

    static List<String> unshadowed(ClassNode target, ClassNode mixin) {
        List<String> gone = new ArrayList<>();
        for (FieldNode f : mixin.fields) {
            if (shadow(f.visibleAnnotations) && target.fields.stream().noneMatch(t -> t.name.equals(f.name) && t.desc.equals(f.desc))) gone.add(f.name);
        }
        for (MethodNode m : mixin.methods) {
            if (shadow(m.visibleAnnotations) && target.methods.stream().noneMatch(t -> t.name.equals(m.name) && t.desc.equals(m.desc))) gone.add(m.name);
        }
        return gone;
    }

    private static boolean shadow(List<AnnotationNode> annotations) {
        return annotations != null && annotations.stream().anyMatch(a -> SHADOW.equals(a.desc));
    }

    private static boolean installed(String modId) {
        LoadingModList mods = LoadingModList.get();
        return mods == null || mods.getModFileById(modId) != null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        try {
            count(targetClassName, targetClass, mixinClassName, mixinInfo);
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("DMZ Zero couldn't count the hooks of {} in {}; the mixin itself applied.", mixinClassName, targetClassName, e);
        }
    }

    private static void count(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        int found = 0, ok = 0;
        ClassNode mixin = mixinInfo.getClassNode(0);
        List<String> missed = new ArrayList<>();
        for (MethodNode handler : mixin.methods) {
            if (injector(handler) == null) continue;
            found++;
            if (called(targetClass, handler)) {
                ok++;
            } else {
                missed.add(mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1) + "." + handler.name);
            }
        }
        synchronized (HookPlugin.class) {
            hooks += found;
            bound += ok;
            applied++;
            if (found == 0 || ok > 0) {
                if (optional(mixin)) optional++;
                else required++;
            }
            MISSED.addAll(missed);
        }
        for (String m : missed) {
            LOG.warn("DMZ Zero's hook {} found nothing in {}, so that part of the feature does nothing. "
                    + "DragonMineZ or another mod may have changed that code.", m, targetClassName);
        }
    }

    static boolean optional(ClassNode mixin) {
        boolean any = false;
        for (MethodNode m : mixin.methods) {
            AnnotationNode a = injector(m);
            if (a == null) continue;
            if (!Integer.valueOf(0).equals(value(a, "require"))) return false;
            any = true;
        }
        return any;
    }

    private static AnnotationNode injector(MethodNode m) {
        if (m.visibleAnnotations == null) return null;
        for (AnnotationNode a : m.visibleAnnotations) {
            if (INJECTORS.contains(a.desc)) return a;
        }
        return null;
    }

    private static Object value(AnnotationNode a, String name) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (name.equals(a.values.get(i))) return a.values.get(i + 1);
        }
        return null;
    }

    private static boolean called(ClassNode target, MethodNode handler) {
        Set<String> names = new HashSet<>();
        for (MethodNode m : target.methods) {
            if (m.desc.equals(handler.desc) && (m.name.equals(handler.name) || m.name.endsWith("$" + handler.name))) names.add(m.name);
        }
        if (names.isEmpty()) return false;
        for (MethodNode m : target.methods) {
            if (m.instructions == null || names.contains(m.name) && m.desc.equals(handler.desc)) continue;
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode call && call.owner.equals(target.name) && names.contains(call.name)
                        && call.desc.equals(handler.desc)) return true;
            }
        }
        return false;
    }

    public static synchronized int hooks() {
        return hooks;
    }

    public static synchronized int bound() {
        return bound;
    }

    public static synchronized int applied() {
        return applied;
    }

    public static synchronized int required() {
        return required;
    }

    public static synchronized int optional() {
        return optional;
    }

    public static synchronized List<String> missed() {
        return List.copyOf(MISSED);
    }
}
