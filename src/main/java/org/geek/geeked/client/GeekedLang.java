package org.geek.geeked.client;

import java.util.Map;

public final class GeekedLang {
   public static final String[] NAMES = new String[]{"English", "Español", "Français", "Deutsch"};
   private static final Map<String, String[]> TEXT = Map.ofEntries(
      Map.entry("Hand position", new String[]{"Posición de la mano", "Position de la main", "Handposition"}),
      Map.entry("Low right", new String[]{"Abajo a la derecha", "En bas à droite", "Unten rechts"}),
      Map.entry("Upright", new String[]{"Vertical", "Verticale", "Aufrecht"}),
      Map.entry("Close-up", new String[]{"De cerca", "Gros plan", "Nahansicht"}),
      Map.entry("Inspect Animations", new String[]{"Animaciones de inspección", "Animations d'inspection", "Inspektion"}),
      Map.entry("Hold a sword and press F", new String[]{"Con una espada, pulsa F", "Épée en main, appuie sur F", "Mit Schwert F drücken"}),
      Map.entry("Choose an item to enable", new String[]{"Elige un objeto", "Choisir un objet", "Gegenstand auswählen"}),
      Map.entry("Wings", new String[]{"Alas", "Ailes", "Flügel"}),
      Map.entry("Flap speed", new String[]{"Aleteo", "Battement", "Flügelschlag"}),
      Map.entry("Size", new String[]{"Tamaño", "Taille", "Größe"}),
      Map.entry("Frost", new String[]{"Hielo", "Givre", "Eis"}),
      Map.entry("Ember", new String[]{"Brasa", "Braise", "Glut"}),
      Map.entry("Rose", new String[]{"Rosa", "Rose", "Rosa"}),
      Map.entry("Pearl", new String[]{"Perla", "Perle", "Perle"}),
      Map.entry("Settings", new String[]{"Ajustes", "Réglages", "Optionen"}),
      Map.entry("Colour", new String[]{"Color", "Couleur", "Farbe"}),
      Map.entry("Theme", new String[]{"Tema", "Thème", "Design"}),
      Map.entry("Language", new String[]{"Idioma", "Langue", "Sprache"}),
      Map.entry("Done", new String[]{"Listo", "Terminé", "Fertig"}),
      Map.entry("Cover, lyrics and controls", new String[]{"Portada, letra y controles", "Pochette, paroles et contrôles", "Cover, Songtext und Steuerung"}),
      Map.entry("Lyrics: on", new String[]{"Letra: sí", "Paroles : oui", "Text: an"}),
      Map.entry("Lyrics: off", new String[]{"Letra: no", "Paroles : non", "Text: aus"}),
      Map.entry("Replaces sun, moon and clouds", new String[]{"Cambia sol, luna y nubes", "Remplace soleil, lune et nuages", "Ersetzt Sonne, Mond und Wolken"}),
      Map.entry("Sounds: on", new String[]{"Sonido: sí", "Sons : oui", "Töne: an"}),
      Map.entry("Sounds: off", new String[]{"Sonido: no", "Sons : non", "Töne: aus"}),
      Map.entry("Lyrics", new String[]{"Letra", "Paroles", "Songtext"}),
      Map.entry("Cover glow", new String[]{"Brillo", "Halo", "Leuchten"}),
      Map.entry("Opacity", new String[]{"Opacidad", "Opacité", "Deckkraft"}),
      Map.entry("Position", new String[]{"Posición", "Position", "Position"}),
      Map.entry("Reset", new String[]{"Reiniciar", "Réinit.", "Zurück"}),
      Map.entry("FPS limit", new String[]{"Límite FPS", "Limite FPS", "FPS-Limit"}),
      Map.entry("Full sky detail", new String[]{"Cielo detallado", "Ciel détaillé", "Volle Details"}),
      Map.entry("Others' cosmetics", new String[]{"Otros jugadores", "Autres joueurs", "Andere Spieler"}),
      Map.entry("Stream mode", new String[]{"Modo directo", "Mode stream", "Stream-Modus"}),
      Map.entry("Options", new String[]{"Opciones", "Options", "Optionen"}),
      Map.entry("Lyric colour",new String[]{"Color de letra","Couleur des paroles","Textfarbe"}),
      Map.entry("End colour",new String[]{"Color final","Couleur finale","Endfarbe"}),
      Map.entry("Audio sync",new String[]{"Sincronización","Synchro audio","Audio-Sync"}),
      Map.entry("3D settings",new String[]{"Ajustes 3D","Réglages 3D","3D-Optionen"}),
      Map.entry("Petals",new String[]{"Pétalos","Pétales","Blütenblätter"}),
      Map.entry("Moon size",new String[]{"Tamaño lunar","Taille de lune","Mondgröße"}),
      Map.entry("Sky", new String[]{"Cielo", "Ciel", "Himmel"}),
      Map.entry("Hide clouds", new String[]{"Sin nubes", "Sans nuages", "Keine Wolken"}),
      Map.entry("Sky fog", new String[]{"Niebla", "Brume", "Nebel"}),
      Map.entry("On", new String[]{"Sí", "Oui", "An"}),
      Map.entry("Off", new String[]{"No", "Non", "Aus"}),
      Map.entry("Light", new String[]{"Ligero", "Léger", "Leicht"}),
      Map.entry("Medium", new String[]{"Medio", "Moyen", "Mittel"}),
      Map.entry("Solid", new String[]{"Sólido", "Opaque", "Fest"})
   );

   private GeekedLang() {
   }

   public static String t(String var0) {
      String[] var1 = TEXT.get(var0);
      return GeekedConfig.language != 0 && var1 != null ? var1[GeekedConfig.language - 1] : var0;
   }
}


