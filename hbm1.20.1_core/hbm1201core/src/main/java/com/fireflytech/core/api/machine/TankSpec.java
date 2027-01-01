package com.fireflytech.core.api.machine;

/** One fluid gauge in a declarative GUI (分析/241 §3.4). */
public record TankSpec(int tankIndex, int x, int y, int width, int height, TankRole role) {
}
