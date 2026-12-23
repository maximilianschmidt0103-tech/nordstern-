package de.nordstern;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Schalter und To-dos, gespeichert in config/nordstern.json. */
public class Einstellungen {
    public boolean totems = true;
    public boolean ruestung = true;
    public boolean werkzeug = true;
    public boolean wegpunkte = true;
    public boolean koordinaten = true;
    public boolean fps = true;
    public boolean uhr = true;
    public boolean todos = true;
    public boolean fadenkreuz = false;
    public boolean payschutz = true;
    public boolean ahschutz = true;
    public List<String> aufgaben = new ArrayList<>();

    private static Path datei() {
        return FabricLoader.getInstance().getConfigDir().resolve("nordstern.json");
    }

    public static Einstellungen laden() {
        try {
            if (Files.exists(datei())) {
                Einstellungen e = new Gson().fromJson(Files.readString(datei(), StandardCharsets.UTF_8), Einstellungen.class);
                if (e != null) {
                    if (e.aufgaben == null) e.aufgaben = new ArrayList<>();
                    return e;
                }
            }
        } catch (IOException | RuntimeException ex) {
            System.err.println("[Nordstern] Einstellungen nicht lesbar: " + ex.getMessage());
        }
        return new Einstellungen();
    }

    public void sichern() {
        try {
            Files.writeString(datei(), new Gson().toJson(this), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            System.err.println("[Nordstern] Speichern fehlgeschlagen: " + ex.getMessage());
        }
    }
}
