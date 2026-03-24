package com.music.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.music.backend.model.LyricsResult;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class LyricsService {

    private final RestTemplate restTemplate;
    private final ObjectMapper mapper = new ObjectMapper();

    public LyricsService() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(3000);
        this.restTemplate = new RestTemplate(factory);
    }

    public LyricsResult getLyrics(String title, String artist) {
        title = cleanTitle(title);
        artist = cleanArtist(artist);

        LyricsResult result = fetchByExactMatch(title, artist);
        if (result != null) return result;

        result = fetchBySearch(title, artist);
        if (result != null) return result;

        return new LyricsResult("", false);
    }

    private String cleanTitle(String title) {
        return title
                .replaceAll("\\(.*?\\)", "")
                .replaceAll("\\[.*?]", "")
                .trim();
    }

    private String cleanArtist(String artist) {
        return artist.split(",")[0].trim();
    }

    private LyricsResult fetchByExactMatch(String title, String artist) {
        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl("https://lrclib.net/api/get")
                    .queryParam("track_name", title)
                    .queryParam("artist_name", artist)
                    .build()
                    .toUriString();

            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = mapper.readTree(response);
            return extractLyrics(root);

        } catch (HttpClientErrorException.NotFound e) {
            System.out.println("LyricsService: Exact match not found, trying search...");
        } catch (Exception e) {
            System.out.println("LyricsService error (exact match): " + e.getMessage());
        }
        return null;
    }

    private LyricsResult fetchBySearch(String title, String artist) {
        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl("https://lrclib.net/api/search")
                    .queryParam("track_name", title)
                    .queryParam("artist_name", artist)
                    .build()
                    .toUriString();

            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = mapper.readTree(response);

            if (root.isArray()) {
                for (JsonNode track : root) {
                    LyricsResult result = extractLyrics(track); // no toString() → no double parse
                    if (result != null) return result;
                }
            }

        } catch (Exception e) {
            System.out.println("LyricsService error (search): " + e.getMessage());
        }
        return null;
    }

    private LyricsResult extractLyrics(JsonNode root) {
        try {
            String synced = root.has("syncedLyrics") && !root.get("syncedLyrics").isNull()
                    ? root.get("syncedLyrics").asText() : "";
            String plain = root.has("plainLyrics") && !root.get("plainLyrics").isNull()
                    ? root.get("plainLyrics").asText() : "";

            if (!synced.isEmpty()) return new LyricsResult(synced, true);
            if (!plain.isEmpty()) return new LyricsResult(plain, false);

        } catch (Exception e) {
            System.out.println("LyricsService error (extract): " + e.getMessage());
        }
        return null;
    }
}