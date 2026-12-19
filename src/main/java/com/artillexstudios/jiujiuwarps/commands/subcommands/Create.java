package com.artillexstudios.jiujiuwarps.commands.subcommands;

import com.artillexstudios.axapi.utils.Cooldown;
import com.artillexstudios.axintegrations.types.CurrencyIntegration;
import com.artillexstudios.axintegrations.types.ProtectionIntegration;
import com.artillexstudios.jiujiuwarps.JiuJiuWarp;
import com.artillexstudios.jiujiuwarps.api.events.JiuJiuWarpCreateEvent;
import com.artillexstudios.jiujiuwarps.api.events.JiuJiuWarpPreCreateEvent;
import com.artillexstudios.jiujiuwarps.enums.Access;
import com.artillexstudios.jiujiuwarps.user.Users;
import com.artillexstudios.jiujiuwarps.user.WarpUser;
import com.artillexstudios.jiujiuwarps.utils.FormatUtils;
import com.artillexstudios.jiujiuwarps.utils.SimpleRegex;
import com.artillexstudios.jiujiuwarps.utils.WarpNameUtils;
import com.artillexstudios.jiujiuwarps.warps.Warp;
import com.artillexstudios.jiujiuwarps.warps.WarpManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static com.artillexstudios.jiujiuwarps.JiuJiuWarp.CONFIG;
import static com.artillexstudios.jiujiuwarps.JiuJiuWarp.MESSAGEUTILS;

public enum Create {
    INSTANCE;

    private final com.artillexstudios.jiujiuwarps.utils.ExpiringIds cooldown = new com.artillexstudios.jiujiuwarps.utils.ExpiringIds();
    private final java.util.Set<String> claimedNames = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final java.util.Set<java.util.UUID> pending = java.util.concurrent.ConcurrentHashMap.newKeySet();
    public void execute(Player sender, String warpName) {
        if (!com.artillexstudios.jiujiuwarps.utils.Tasks.owns(sender)) { com.artillexstudios.jiujiuwarps.utils.Tasks.player(sender, () -> execute(sender,warpName)); return; }
        if (pending.contains(sender.getUniqueId())) return;
        WarpUser user = Users.get(sender);
        long limit = user.getWarpLimit();
        long warps = WarpManager.getWarps(sender).size();
        if (limit <= warps) {
            MESSAGEUTILS.sendLang(sender, "errors.limit-reached",
                    Map.of("%current%", "" + warps, "%limit%", "" + limit));
            return;
        }

        Location warpLocation = sender.getLocation();
        String warpWorldName = warpLocation.getWorld().getName();
        Location databaseLocation = warpLocation.clone();
        databaseLocation.setWorld(null);
        if (SimpleRegex.matches(CONFIG.getStringList("disallowed-worlds"), warpWorldName)) {
            MESSAGEUTILS.sendLang(sender, "errors.disallowed-world");
            return;
        }

        if (!ProtectionIntegration.hasPermission(sender, warpLocation, ProtectionIntegration.Permission.BREAK)) {
            MESSAGEUTILS.sendLang(sender, "errors.cannot-create-here");
            return;
        }

        switch (WarpNameUtils.isAllowed(warpName)) {
            case DISALLOWED -> {
                MESSAGEUTILS.sendLang(sender, "errors.disallowed-name-blacklisted");
                return;
            }
            case CONTAINS_SPACES -> {
                MESSAGEUTILS.sendLang(sender, "errors.disallowed-name-space");
                return;
            }
            case INVALID_LENGTH -> {
                MESSAGEUTILS.sendLang(sender, "errors.disallowed-name-length");
                return;
            }
        }

        Warp foundWarp = WarpManager.getWarp(warpName, CONFIG.getBoolean("warp-naming.case-sensitive", false));
        if (foundWarp != null) {
            MESSAGEUTILS.sendLang(sender, "errors.name-exists");
            return;
        }

        Warp warp = new Warp(
                null,
                System.currentTimeMillis(),
                null,
                warpName,
                warpLocation,
                warpLocation.getWorld().getName(),
                null,
                sender.getUniqueId(),
                sender.getName(),
                Access.PUBLIC,
                null,
                0,
                0,
                null
        );

        boolean creationPaid = CONFIG.getBoolean("warp-creation-cost.enabled", false);
        double price = creationPaid ? CONFIG.getDouble("warp-creation-cost.price", 1000) : 0;

        JiuJiuWarpPreCreateEvent preCreateEvent = new JiuJiuWarpPreCreateEvent(sender, warp, price);
        Bukkit.getServer().getPluginManager().callEvent(preCreateEvent);
        if (preCreateEvent.isCancelled()) return;
        price = preCreateEvent.getCreationPrice();

        String nameKey = CONFIG.getBoolean("warp-naming.case-sensitive", false) ? warpName : warpName.toLowerCase(java.util.Locale.ROOT);
        com.artillexstudios.jiujiuwarps.utils.BoundedTaskQueue.Reservation reserved = null;
        CurrencyIntegration integration;
        CompletableFuture<Boolean> future = CompletableFuture.completedFuture(true);
        if (creationPaid & price > 0) {
            String currStr = CONFIG.getString("warp-creation-cost.currency", "Experience");
            integration = CurrencyIntegration.one(currStr);
            if (integration != null) {
                // not enough balance
                if (integration.getBalance(sender) < price) {
                    MESSAGEUTILS.sendLang(sender, "errors.create-not-enough-currency", Map.of(
                            "%price%", FormatUtils.formatCurrency(integration, price)
                    ));
                    return;
                }
                // confirmation
                if (CONFIG.getBoolean("warp-creation-cost.confirm", true) && !cooldown.has(sender.getUniqueId())) {
                    cooldown.add(sender.getUniqueId(), 10_000L);
                    MESSAGEUTILS.sendLang(sender, "create.confirm", Map.of(
                            "%price%", FormatUtils.formatCurrency(integration, price)
                    ));
                    return;
                }
                reserved = JiuJiuWarp.getThreadedQueue().reserve();
                if (reserved == null) { com.artillexstudios.jiujiuwarps.guis.Admission.busy(sender); return; }

            }
        } else {
            integration = null;
        }

        if (reserved == null) reserved = JiuJiuWarp.getThreadedQueue().reserve();
        if (reserved == null) { com.artillexstudios.jiujiuwarps.guis.Admission.busy(sender); return; }
        if (!claimedNames.add(nameKey)) { reserved.close(); MESSAGEUTILS.sendLang(sender,"errors.name-exists"); return; }
        pending.add(sender.getUniqueId());
        if (creationPaid && price > 0 && integration != null) {
            try { future = integration.takeBalance(sender.getUniqueId(), price); }
            catch(Throwable error) { reserved.close(); pending.remove(sender.getUniqueId()); claimedNames.remove(nameKey); throw error; }
        }
        final var slot = reserved;
        final double finalPrice = price;
        future.whenComplete((success,error)->{
            if (error != null || !Boolean.TRUE.equals(success)) { slot.close(); pending.remove(sender.getUniqueId()); claimedNames.remove(nameKey); return; }
            slot.submit(()->{
                if(JiuJiuWarp.getDatabase().warpExists(warpName)) throw new IllegalStateException("Warp name was claimed during creation");
                int id=JiuJiuWarp.getDatabase().createWarp(sender.getUniqueId(), warpWorldName, databaseLocation, warpName);
                if(id<0) throw new IllegalStateException("Warp creation failed");
                warp.setId(id);
                WarpManager.add(warp);
                com.artillexstudios.jiujiuwarps.utils.Tasks.player(sender,()->{
                    Bukkit.getPluginManager().callEvent(new JiuJiuWarpCreateEvent(sender,warp,finalPrice));
                    MESSAGEUTILS.sendLang(sender,"create.created",Map.of("%warp%",warpName,"%price%",FormatUtils.formatCurrency(integration,finalPrice)));
                });
            }).whenComplete((v,e)->{ pending.remove(sender.getUniqueId()); claimedNames.remove(nameKey); });
        });
    }
}
