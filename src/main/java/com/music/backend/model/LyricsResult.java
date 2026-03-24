package com.music.backend.model;

public class LyricsResult {

    private String lyrics;
    private boolean isSynced;

    public LyricsResult(String lyrics, boolean isSynced) {
        this.lyrics = lyrics;
        this.isSynced = isSynced;
    }

    public String getLyrics() {
        return lyrics;
    }

    public boolean isSynced() {
        return isSynced;
    }
}