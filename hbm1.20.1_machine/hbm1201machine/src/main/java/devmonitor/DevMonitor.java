package devmonitor;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Dev-only 运行时监视器入口。
 *
 * 只在开发环境（非 production）生效：生产环境 FMLEnvironment.production == true，
 * 构造函数直接返回、不注册任何监听，零副作用。无 mixin：纯 Forge 事件总线 + JMX + 栈分析。
 *
 * 接入方式见 README.md（把 devmonitor 包放入 MDK，并在 mods.toml 追加 devmonitor 声明）。
 */
@Mod("devmonitor")
public class DevMonitor {
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final boolean ENABLED = !FMLEnvironment.production;

    public DevMonitor() {
        if (!ENABLED) {
            return;
        }
        LOGGER.warn("[devmonitor] 开发监视已启用（dev-only，生产发布前请移除本包）");
        MinecraftForge.EVENT_BUS.register(new TickWatchdog());
        MinecraftForge.EVENT_BUS.register(new Sampler());
        MinecraftForge.EVENT_BUS.register(new MemoryLeakDetector());
        MinecraftForge.EVENT_BUS.register(new ResourceLeakDetector());
        new ModProfiler(); // 采样式剖析器：自建守护线程，无需事件总线
    }
}
