package com.music.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.music.backend.model.SongResponse;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.entity.mime.MultipartEntityBuilder;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Value;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Service
public class ACRCloudService {

    @Value("${acrcloud.access-key}")
    private String accessKey;

    @Value("${acrcloud.access-secret}")
    private String accessSecret;

    @Value("${acrcloud.host}")
    private String host;

    public SongResponse identifySong(byte[] audioData) throws Exception {

        String httpMethod = "POST";
        String httpUri = "/v1/identify";
        String dataType = "audio";
        String signatureVersion = "1";
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);

        String stringToSign = httpMethod + "\n" +
                httpUri + "\n" +
                accessKey + "\n" +
                dataType + "\n" +
                signatureVersion + "\n" +
                timestamp;

        String signature = generateSignature(stringToSign, accessSecret);

        String url = "http://" + host + "/v1/identify";

        var multipartEntity = MultipartEntityBuilder.create()
                .addTextBody("access_key", accessKey)
                .addTextBody("sample_bytes", String.valueOf(audioData.length))
                .addTextBody("timestamp", timestamp)
                .addTextBody("signature", signature)
                .addTextBody("data_type", dataType)
                .addTextBody("signature_version", signatureVersion)
                .addBinaryBody("sample", audioData, ContentType.DEFAULT_BINARY, "sample.mp3")
                .build();

        HttpPost httpPost = new HttpPost(url);
        httpPost.setEntity(multipartEntity);

        String responseBody;
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            responseBody = httpClient.execute(httpPost, response ->
                    EntityUtils.toString(response.getEntity()));
        }

        System.out.println("ACRCloud Response: " + responseBody);

        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(responseBody);

        JsonNode musicArray = root.path("metadata").path("music");

        if (musicArray.isMissingNode() || !musicArray.isArray() || musicArray.isEmpty()) {
            throw new RuntimeException("No music detected from ACRCloud");
        }

        JsonNode music = musicArray.get(0);

        SongResponse song = new SongResponse();
        song.setTitle(music.path("title").asText());
        song.setArtist(music.path("artists").get(0).path("name").asText());
        song.setOffset(music.path("play_offset_ms").asInt() / 1000);

// Replace the YouTube block with this:
        JsonNode youtube = music.path("external_metadata").path("youtube");
        if (!youtube.isMissingNode()) {
            String vid = youtube.path("vid").asText();
            if (!vid.isEmpty()) {
                // maxresdefault sometimes 404s — use hqdefault as it always exists
                song.setAlbumArt("https://img.youtube.com/vi/" + vid + "/hqdefault.jpg");
                System.out.println("Album art from YouTube: " + song.getAlbumArt());
            }
        }

        // Fallback: iTunes Search API — free, no key, high-res art
        if (song.getAlbumArt() == null || song.getAlbumArt().isEmpty()) {
            String itunesArt = fetchAlbumArtFromItunes(song.getTitle(), song.getArtist());
            song.setAlbumArt(itunesArt);
            System.out.println("Album art from iTunes: " + itunesArt);
        }

        return song;
    }

    private String fetchAlbumArtFromItunes(String title, String artist) {
        try {
            String query = (artist + " " + title)
                    .replaceAll("[&]", "and")
                    .replaceAll("[^a-zA-Z0-9 ]", "")
                    .trim()
                    .replace(" ", "+");

            String url = "https://itunes.apple.com/search?term=" + query +
                    "&media=music&limit=1&entity=song";

            System.out.println("iTunes search URL: " + url);

            RestTemplate rest = new RestTemplate();
            String response = rest.getForObject(url, String.class);

            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(response);
            JsonNode results = root.path("results");

            if (results.isArray() && !results.isEmpty()) {
                String artUrl = results.get(0).path("artworkUrl100").asText("");
                if (!artUrl.isEmpty()) {
                    // Upgrade from 100x100 to 600x600
                    return artUrl.replace("100x100bb", "600x600bb");
                }
            }
        } catch (Exception e) {
            System.out.println("iTunes art fetch error: " + e.getMessage());
        }
        return "";
    }

    private String generateSignature(String data, String key) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA1");
        SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(), "HmacSHA1");
        mac.init(secretKey);
        byte[] rawHmac = mac.doFinal(data.getBytes());
        return Base64.getEncoder().encodeToString(rawHmac);
    }
}