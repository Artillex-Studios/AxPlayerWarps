package com.artillexstudios.jiujiuwarps.guis;
import com.artillexstudios.jiujiuwarps.JiuJiuWarp;
import com.artillexstudios.axapi.utils.StringUtils;
import org.bukkit.entity.Player;
public final class Admission {
    public static void run(Player player,Runnable action) {
        if (!JiuJiuWarp.getThreadedQueue().withAdmission(action)) busy(player);
    }
    public static void busy(Player player) {
        player.sendMessage(StringUtils.formatToString(JiuJiuWarp.CONFIG.getString("performance.busy-message","&c操作繁忙，请稍后再试。")));
    }
}
