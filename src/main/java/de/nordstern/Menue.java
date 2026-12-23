package de.nordstern;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;

/** Das Menü auf Taste J. */
public class Menue extends Screen {
    private final Einstellungen e;
    private int nr;

    public Menue(Einstellungen e) {
        super(Component.literal("Nordstern"));
        this.e = e;
    }

    @Override
    protected void init() {
        nr = 0;
        schalter("Totem-Zähler", () -> e.totems, () -> e.totems = !e.totems);
        schalter("Rüstungswarnung", () -> e.ruestung, () -> e.ruestung = !e.ruestung);
        schalter("Werkzeugwarnung", () -> e.werkzeug, () -> e.werkzeug = !e.werkzeug);
        schalter("Wegpunkte", () -> e.wegpunkte, () -> e.wegpunkte = !e.wegpunkte);
        schalter("Koordinaten", () -> e.koordinaten, () -> e.koordinaten = !e.koordinaten);
        schalter("FPS", () -> e.fps, () -> e.fps = !e.fps);
        schalter("Uhrzeit", () -> e.uhr, () -> e.uhr = !e.uhr);
        schalter("To-do-Liste", () -> e.todos, () -> e.todos = !e.todos);
        schalter("Punkt-Fadenkreuz", () -> e.fadenkreuz, () -> e.fadenkreuz = !e.fadenkreuz);
        schalter("/pay-Schutz", () -> e.payschutz, () -> e.payschutz = !e.payschutz);
        schalter("/ah sell-Schutz", () -> e.ahschutz, () -> e.ahschutz = !e.ahschutz);
        addRenderableWidget(Button.builder(Component.literal("Fertig"), b -> onClose())
            .bounds(width / 2 - 75, 40 + 6 * 24 + 8, 150, 20).build());
    }

    private void schalter(String name, BooleanSupplier wert, Runnable umschalten) {
        int x = width / 2 - 155 + (nr % 2) * 160;
        int y = 40 + (nr / 2) * 24;
        nr++;
        addRenderableWidget(Button.builder(text(name, wert.getAsBoolean()), b -> {
            umschalten.run();
            e.sichern();
            b.setMessage(text(name, wert.getAsBoolean()));
        }).bounds(x, y, 150, 20).build());
    }

    private static Component text(String name, boolean an) {
        return Component.literal(name + ": " + (an ? "§aAn" : "§cAus"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mausX, int mausY, float delta) {
        super.extractRenderState(g, mausX, mausY, delta);
        g.centeredText(font, title, width / 2, 20, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
