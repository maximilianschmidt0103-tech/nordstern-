package de.nordstern;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Speichert Wegpunkte lokal in config/nordstern-wegpunkte.json. */
public class Wegpunkte {
    public record Punkt(String name, String ort, double x, double y, double z) {}

    private final Path datei = FabricLoader.getInstance().getConfigDir().resolve("nordstern-wegpunkte.json");
    private final List<Punkt> punkte = new ArrayList<>();

    public List<Punkt> alle() {
        return punkte;
    }

    public void laden() {
        if (!Files.exists(datei)) return;
        try {
            List<Punkt> gelesen = new Gson().fromJson(
                Files.readString(datei, StandardCharsets.UTF_8),
                new TypeToken<List<Punkt>>() {}.getType());
            if (gelesen != null) punkte.addAll(gelesen);
        } catch (IOException | RuntimeException e) {
            System.err.println("[Nordstern] Wegpunkte nicht lesbar: " + e.getMessage());
        }
    }

    public boolean setzen(Punkt neu) {
        punkte.removeIf(p -> p.name().equals(neu.name()) && p.ort().equals(neu.ort()));
        punkte.add(neu);
        return sichern();
    }

    public boolean entfernen(String name, String ort) {
        boolean weg = punkte.removeIf(p -> p.name().equals(name) && p.ort().equals(ort));
        if (weg) sichern();
        return weg;
    }

    private boolean sichern() {
        try {
            Files.writeString(datei, new Gson().toJson(punkte), StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            System.err.println("[Nordstern] Speichern fehlgeschlagen: " + e.getMessage());
            return false;
        }
    }
}
