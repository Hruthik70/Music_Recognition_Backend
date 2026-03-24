package com.music.backend.model;

import java.util.List;

public class SongResponse {
    private String title;
    private String artist;
    private int offset;
    private boolean synced;
    private List<?> lyrics;
    private int currentIndex;
    private String albumArt;  // ← new

    public String getAlbumArt() { return albumArt; }
    public void setAlbumArt(String albumArt) { this.albumArt = albumArt; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getArtist() { return artist; }
    public void setArtist(String artist) { this.artist = artist; }

    public int getOffset() { return offset; }
    public void setOffset(int offset) { this.offset = offset; }

    public boolean isSynced() { return synced; }
    public void setSynced(boolean synced) { this.synced = synced; }

    public List<?> getLyrics() { return lyrics; }
    public void setLyrics(List<?> lyrics) { this.lyrics = lyrics; }

    public int getCurrentIndex() { return currentIndex; }
    public void setCurrentIndex(int currentIndex) { this.currentIndex = currentIndex; }
}