package me.terreno;

import org.bukkit.Location;

import java.util.UUID;

/** Terreno retangular, do fundo ao topo do mundo. */
record Plot(UUID dono, String mundo, int x1, int x2, int z1, int z2) {

    long area() {
        return (long) (x2 - x1 + 1) * (z2 - z1 + 1);
    }

    boolean contem(Location l) {
        return l.getWorld() != null && l.getWorld().getName().equals(mundo)
                && l.getBlockX() >= x1 && l.getBlockX() <= x2
                && l.getBlockZ() >= z1 && l.getBlockZ() <= z2;
    }

    boolean cruza(Plot o) {
        return mundo.equals(o.mundo) && x1 <= o.x2 && x2 >= o.x1 && z1 <= o.z2 && z2 >= o.z1;
    }
}
