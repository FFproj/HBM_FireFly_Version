package devmonitor;

/**
 * 线程栈帧归属判断：区分「原版/框架代码」与「模组自己的代码」。
 *
 * 溯源的核心思路：栈里第一个不属于框架/原版包的栈帧，就是当前正在执行的模组代码，
 * 把它标记出来即可定位到"哪个 mod 的哪个类在吃 tick / 触发问题"。
 */
public final class ModAttribution {
    private ModAttribution() {}

    // 这些前缀视为"框架/原版/第三方基础设施"，不当作元凶。可按需增删。
    private static final String[] FRAMEWORK_PREFIXES = {
        "java.", "javax.", "jdk.", "sun.", "com.sun.",
        "net.minecraft.", "com.mojang.", "it.unimi.",
        "com.google.", "org.apache.", "org.objectweb.", "io.netty.",
        "net.minecraftforge.eventbus.", "net.minecraftforge.fml.", "net.minecraftforge.common.",
        "net.minecraftforge.server.", "net.minecraftforge.registries.", "net.minecraftforge.network.",
        "net.minecraftforge.client.", "net.minecraftforge.gametest.", "net.minecraftforge.api.",
        "net.minecraftforge.coremod.", "cpw.mods.", "com.electronwill.", "org.slf4j.",
        "org.jetbrains.", "org.spongepowered.", "devmonitor."
    };

    public static boolean isFramework(String className) {
        for (String prefix : FRAMEWORK_PREFIXES) {
            if (className.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /** 返回栈里第一个"模组自己"的栈帧（用于溯源），找不到返回 null。 */
    public static StackTraceElement firstModFrame(StackTraceElement[] stack) {
        for (StackTraceElement frame : stack) {
            if (!isFramework(frame.getClassName())) {
                return frame;
            }
        }
        return null;
    }
}
