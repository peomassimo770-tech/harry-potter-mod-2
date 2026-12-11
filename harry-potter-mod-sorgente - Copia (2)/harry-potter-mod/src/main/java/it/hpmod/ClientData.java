package it.hpmod;

import java.util.HashSet;
import java.util.Set;

/** Dati ricevuti dal server, usati dal libro degli incantesimi. */
public final class ClientData {
    public static int level = 0;
    public static Set<String> unlocked = new HashSet<>();
    public static String selected = "";

    private ClientData() {}
}
