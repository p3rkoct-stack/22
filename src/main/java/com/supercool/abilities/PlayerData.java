package com.supercool.abilities;

/** What gets saved for each player in data.yml. */
public class PlayerData {
    public String name = "";
    public String kit = null;
    public int score = 0;          // kills minus deaths
    public boolean banned = false;
    public int sandKills = 0;      // Anubis secret
    public boolean cursedUnlocked = false;
    public int form = 0;           // Anubis: 0 normal, 1 cursed
    public int selected = 0;       // power used by the F key
}
