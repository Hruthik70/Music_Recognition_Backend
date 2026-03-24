package com.music.backend.controller;

import com.music.backend.lyrics.LRCParser;
import com.music.backend.lyrics.LyricSyncService;
import com.music.backend.model.SongResponse;
import com.music.backend.service.ACRCloudService;
import com.music.backend.service.LyricsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/music")
public class MusicController {

    @Autowired
    private ACRCloudService acrCloudService;

    @Autowired
    private LyricsService lyricsService;

    @GetMapping("/test")
    public String test() {
        return "Backend is working 🚀";
    }

    @PostMapping("/identify")
    public SongResponse identify(@RequestParam("file") MultipartFile file) throws Exception {
        byte[] audioBytes = file.getBytes();
        return acrCloudService.identifySong(audioBytes);
    }

    @GetMapping("/lyrics/test")
    public String testLyrics() {
        String lrc = """
            [01:25] I remember when I first noticed
            [01:28] That you liked me back
            [01:32] We were sitting down in a restaurant
            """;
        var parsed = LRCParser.parse(lrc);
        var line = LyricSyncService.getCurrentLine(parsed, 87);
        return line.getText();
    }

    @PostMapping("/full")
    public Map<String, Object> full(@RequestParam("file") MultipartFile file) throws Exception {

        byte[] audioBytes = file.getBytes();

        // 1. Identify song
        SongResponse song = acrCloudService.identifySong(audioBytes);
        System.out.println("Identified: " + song.getTitle() + " - " + song.getArtist());

        // 2. Get lyrics — getLyrics() returns LyricsResult, call .getLyrics() for the string
        var lyricsResult = lyricsService.getLyrics(song.getTitle(), song.getArtist());
        System.out.println("Lyrics isSynced: " + lyricsResult.isSynced());
        System.out.println("Lyrics preview: " + lyricsResult.getLyrics().substring(0, Math.min(100, lyricsResult.getLyrics().length())));

        Map<String, Object> response = new HashMap<>();
        response.put("title", song.getTitle());
        response.put("artist", song.getArtist());
        response.put("offset", song.getOffset());
        response.put("synced", lyricsResult.isSynced());
        response.put("albumArt", song.getAlbumArt() != null ? song.getAlbumArt() : "");

        if (lyricsResult.isSynced() && !lyricsResult.getLyrics().isEmpty()) {
            // 3. Parse full LRC into list
            var parsed = LRCParser.parse(lyricsResult.getLyrics());
            int currentIndex = LyricSyncService.getCurrentIndex(parsed, song.getOffset());

            response.put("lyrics", parsed);         // full list → Flutter uses this
            response.put("currentIndex", currentIndex);

        } else if (!lyricsResult.getLyrics().isEmpty()) {
            // Plain lyrics — split by line, no timestamps
            List<Map<String, Object>> plainLines = Arrays.stream(lyricsResult.getLyrics().split("\n"))
                    .filter(l -> !l.isBlank())
                    .map(l -> {
                        Map<String, Object> entry = new HashMap<>();
                        entry.put("time", 0);
                        entry.put("text", l.trim());
                        return entry;
                    })
                    .collect(Collectors.toList());

            response.put("lyrics", plainLines);
            response.put("currentIndex", 0);

        } else {
            System.out.println("No lyrics found for: " + song.getTitle());
            response.put("lyrics", Collections.emptyList());
            response.put("currentIndex", -1);
        }

        return response;
    }
}