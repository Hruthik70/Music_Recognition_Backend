package com.music.backend.lyrics;

import java.util.*;
import java.util.regex.*;

public class LRCParser {

    public static List<LyricLine> parse(String lrc) {
        List<LyricLine> lyrics = new ArrayList<>();

        Pattern pattern = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)](.*)");

        String[] lines = lrc.split("\n");

        for (String line : lines) {
            Matcher matcher = pattern.matcher(line);

            if (matcher.matches()) {
                int minutes = Integer.parseInt(matcher.group(1));
                double seconds = Double.parseDouble(matcher.group(2));

                int totalSeconds = (int) (minutes * 60 + seconds);
                String text = matcher.group(3).trim();

                lyrics.add(new LyricLine(totalSeconds, text));
            }
        }

        return lyrics;
    }
}