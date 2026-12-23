package de.nordstern;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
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
    private Einstellungen e;
    private String wartend = "";
    private long wartendSeit;

    @Override
    public void onInitializeClient() {
        wegpunkte.laden();
        e = Einstellungen.laden();

        KeyMapping taste = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.nordstern.menue", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (taste.consumeClick()) mc.gui.setScreen(new Menue(e));
        });

        ClientSendMessageEvents.ALLOW_COMMAND.register(this::befehlErlaubt);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            dispatcher.register(ClientCommands.literal("todo")
                .then(ClientCommands.literal("add")
                    .then(ClientCommands.argument("text", StringArgumentType.greedyString())
                        .executes(c -> {
                            e.aufgaben.add(StringArgumentType.getString(c, "text"));
                            e.sichern();
                            c.getSource().sendFeedback(Component.literal("To-do gespeichert."));
                            return 1;
                        })))
                .then(ClientCommands.literal("done")
                    .executes(c -> {
                        if (!e.aufgaben.isEmpty()) e.aufgaben.remove(0);
                        e.sichern();
                        c.getSource().sendFeedback(Component.literal("Oberstes To-do entfernt."));
                        return 1;
                    })));
        });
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

    /** Fragt bei /pay und /ah sell nach: derselbe Befehl muss innerhalb von 10 s nochmal kommen. */
    private boolean befehlErlaubt(String befehl) {
        String k = befehl.toLowerCase(java.util.Locale.ROOT).trim();
        boolean schuetzen = (e.payschutz && k.startsWith("pay ")) || (e.ahschutz && k.startsWith("ah sell "));
        if (!schuetzen) return true;
        long jetzt = System.currentTimeMillis();
        if (k.equals(wartend) && jetzt - wartendSeit < 10_000) {
            wartend = "";
            return true;
        }
        wartend = k;
        wartendSeit = jetzt;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null) p.sendSystemMessage(Component.literal(
            "§e[Nordstern] Sicher? /" + befehl + " §7Zum Bestätigen innerhalb von 10 s nochmal senden."));
        return false;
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

    private int zeile(GuiGraphicsExtractor g, Minecraft mc, int y, String text, int farbe) {
        g.text(mc.font, text, 5, y, farbe);
        return y + 11;
    }

    private int warnung(GuiGraphicsExtractor g, Minecraft mc, int y, String name, ItemStack s) {
        if (!s.isDamageableItem()) return y;
        int prozent = 100 * (s.getMaxDamage() - s.getDamageValue()) / s.getMaxDamage();
        return prozent <= 15 ? zeile(g, mc, y, name + " fast kaputt: " + prozent + " %", ROT) : y;
    }

    private void zeichnen(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;

        int y = 5;
        if (e.fadenkreuz) {
            int mx = g.guiWidth() / 2;
            int my = g.guiHeight() / 2;
            g.fill(mx - 1, my - 1, mx + 1, my + 1, ROT);
        }
        if (e.fps) y = zeile(g, mc, y, "FPS: " + mc.getFps(), WEISS);
        if (e.uhr) y = zeile(g, mc, y, "Uhr: " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), WEISS);
        if (e.koordinaten) y = zeile(g, mc, y, "XYZ: " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ()
            + " (" + p.getDirection().getName() + ")", WEISS);
        if (e.totems) {
            int totems = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.is(Items.TOTEM_OF_UNDYING)) totems += s.getCount();
            }
            y = zeile(g, mc, y, "Totems: " + totems, totems == 0 ? ROT : WEISS);
        }
        if (e.ruestung) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            String[] namen = {"Helm", "Brustplatte", "Hose", "Schuhe"};
            for (int i = 0; i < slots.length; i++) {
                y = warnung(g, mc, y, namen[i], p.getItemBySlot(slots[i]));
            }
        }
        if (e.werkzeug) y = warnung(g, mc, y, "Item in der Hand", p.getMainHandItem());
        if (e.todos) {
            for (String t : e.aufgaben) y = zeile(g, mc, y, "- " + t, WEISS);
        }
        if (!e.wegpunkte) return;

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
