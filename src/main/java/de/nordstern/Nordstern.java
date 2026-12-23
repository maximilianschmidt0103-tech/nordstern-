package de.nordstern;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class Nordstern implements ClientModInitializer {
    private static final int WEISS = 0xFFFFFFFF;
    private static final int ROT = 0xFFFF5555;
    private static final int GELB = 0xFFFFFF55;
    private static final String[] PFEILE = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private final Wegpunkte wegpunkte = new Wegpunkte();

    @Override
    public void onInitializeClient() {
        wegpunkte.laden();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nordstern", "hud"), this::zeichnen);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(ClientCommands.literal("wp")
                .then(ClientCommands.literal("add")
                    .then(ClientCommands.argument("name", StringArgumentType.word())
                        .executes(c -> speichern(c.getSource(), StringArgumentType.getString(c, "name")))))
                .then(ClientCommands.literal("del")
                    .then(ClientCommands.argument("name", StringArgumentType.word())
                        .executes(c -> loeschen(c.getSource(), StringArgumentType.getString(c, "name")))))));
    }

    /** Server und Dimension, damit Wegpunkte nicht durcheinandergeraten. */
    private String ort(Minecraft mc) {
        String server = mc.getCurrentServer() == null ? "einzelspieler" : mc.getCurrentServer().ip;
        return server + "|" + mc.level.dimension().toString();
    }

    private int speichern(FabricClientCommandSource quelle, String name) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        boolean ok = wegpunkte.setzen(new Wegpunkte.Punkt(name, ort(mc), p.getX(), p.getY(), p.getZ()));
        quelle.sendFeedback(Component.literal(ok
            ? "Wegpunkt '" + name + "' gespeichert."
            : "Speichern fehlgeschlagen (gilt nur bis zum Neustart)."));
        return 1;
    }

    private int loeschen(FabricClientCommandSource quelle, String name) {
        boolean ok = wegpunkte.entfernen(name, ort(Minecraft.getInstance()));
        quelle.sendFeedback(Component.literal(ok
            ? "Wegpunkt '" + name + "' gelöscht."
            : "Kein Wegpunkt '" + name + "' gefunden."));
        return 1;
    }

    private void zeichnen(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;

        int y = 5;
        int totems = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(Items.TOTEM_OF_UNDYING)) totems += s.getCount();
        }
        g.text(mc.font, "Totems: " + totems, 5, y, totems == 0 ? ROT : WEISS);
        y += 11;

        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        String[] namen = {"Helm", "Brustplatte", "Hose", "Schuhe"};
        for (int i = 0; i < slots.length; i++) {
            ItemStack s = p.getItemBySlot(slots[i]);
            if (!s.isDamageableItem()) continue;
            int prozent = 100 * (s.getMaxDamage() - s.getDamageValue()) / s.getMaxDamage();
            if (prozent <= 15) {
                g.text(mc.font, namen[i] + " fast kaputt: " + prozent + " %", 5, y, ROT);
                y += 11;
            }
        }

        String hier = ort(mc);
        for (Wegpunkte.Punkt w : wegpunkte.alle()) {
            if (!w.ort().equals(hier)) continue;
            double dx = w.x() - p.getX();
            double dz = w.z() - p.getZ();
            double ziel = Math.toDegrees(Math.atan2(-dx, dz));
            double winkel = ((ziel - p.getYRot()) % 360 + 360) % 360;
            String pfeil = PFEILE[(int) Math.round(winkel / 45) % 8];
            int meter = (int) Math.sqrt(dx * dx + dz * dz);
            g.text(mc.font, pfeil + " " + w.name() + " " + meter + " m", 5, y, GELB);
            y += 11;
        }
    }
}
