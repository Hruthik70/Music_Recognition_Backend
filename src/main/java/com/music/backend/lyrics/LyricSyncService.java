package com.music.backend.lyrics;

import java.util.List;

public class LyricSyncService {

    public static LyricLine getCurrentLine(List<LyricLine> lyrics, int currentTime) {

        LyricLine result = null;

        for (LyricLine line : lyrics) {
            if (line.getTime() <= currentTime) {
                result = line;
            } else {
                break;
            }
        }

        return result;
    }

    public static int getCurrentIndex(List<LyricLine> lyrics, int currentTime) {

        if (lyrics.isEmpty()) return -1;

        int index = 0;

        for (int i = 0; i < lyrics.size(); i++) {
            if (lyrics.get(i).getTime() <= currentTime) {
                index = i;
            } else {
                break;
            }
        }

        return index;
    }
}