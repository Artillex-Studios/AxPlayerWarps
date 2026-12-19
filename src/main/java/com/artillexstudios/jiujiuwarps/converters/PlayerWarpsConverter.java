package com.artillexstudios.jiujiuwarps.converters;

import com.artillexstudios.axapi.utils.StringUtils;
import com.artillexstudios.jiujiuwarps.JiuJiuWarp;
import com.artillexstudios.jiujiuwarps.enums.Access;
import com.artillexstudios.jiujiuwarps.warps.Warp;
import com.artillexstudios.jiujiuwarps.warps.WarpManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class PlayerWarpsConverter implements Converter {
    private final String url = "jdbc:sqlite:plugins/PlayerWarps/data/database.db";

    public Connection getConnection() {
        try {
            return DriverManager.getConnection(url);
        } catch (Exception ex) {
            ex.printStackTrace();
            return null;
        }
    }

    @Override
    public void run() {
        String sql = "SELECT name, uuid, world, x, y, z, pitch, yaw, description, date FROM playerwarps_warps;";
        Set<OfflinePlayer> players = new HashSet<>();
        int warps = 0;
        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    UUID ownerUuid = UUID.fromString(rs.getString(2));
                    OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(ownerUuid);
                    players.add(offlinePlayer);
                    warps++;
                    String worldName = rs.getString(3);
                    Location location = new Location(null, rs.getDouble(4), rs.getDouble(5), rs.getDouble(6), rs.getFloat(7), rs.getFloat(8));
                    int id = JiuJiuWarp.getDatabase().createWarp(ownerUuid, worldName, location, rs.getString(1));
                    Warp warp = new Warp(id, System.currentTimeMillis(), rs.getString(9), rs.getString(1), location, worldName, null, ownerUuid, offlinePlayer.getName(), Access.PUBLIC, null, 0, 0, null);
                    WarpManager.add(warp);
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        Bukkit.getConsoleSender().sendMessage(StringUtils.formatToString("&#33FF33[JiuJiuWarp] Finished converting " + warps + " warps of " + players.size() + " players!"));
    }
}
