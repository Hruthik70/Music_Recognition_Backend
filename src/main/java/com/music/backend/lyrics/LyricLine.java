package com.music.backend.lyrics;

public class LyricLine {
    private int time;
    private String text;

    public LyricLine(int time, String text) {
        this.time = time;
        this.text = text;
    }

    public int getTime() { return time; }
    public String getText() { return text; }
}