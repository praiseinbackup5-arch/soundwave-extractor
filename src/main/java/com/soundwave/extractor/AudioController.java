package com.soundwave.extractor;

import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
public class AudioController {

    // Simple in-memory cache: videoId -> { url, timestamp }
    private final Map<String, CachedUrl> cache = new HashMap<>();
    private static final long CACHE_EXPIRY_MS = 2 * 60 * 60 * 1000; // 2 hours

    @GetMapping("/audio")
    public Map<String, String> getAudioUrl(@RequestParam String videoId) {
        try {
            // Check cache first
            CachedUrl cached = cache.get(videoId);
            if (cached != null && !cached.isExpired()) {
                return Map.of("audioUrl", cached.url, "source", "cache");
            }

            // Initialize NewPipe
            NewPipe.init(DownloaderImpl.getInstance());

            // Extract stream info
            String youtubeUrl = "https://www.youtube.com/watch?v=" + videoId;
            StreamInfo info = StreamInfo.getInfo(ServiceList.YouTube, youtubeUrl);

            // Get best audio stream
            AudioStream bestAudio = info.getAudioStreams()
                    .stream()
                    .max((a, b) -> Integer.compare(a.getBitrate(), b.getBitrate()))
                    .orElseThrow(() -> new RuntimeException("No audio streams found"));

            String audioUrl = bestAudio.getContent();

            // Cache it
            cache.put(videoId, new CachedUrl(audioUrl));

            return Map.of("audioUrl", audioUrl, "source", "fresh");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500)
                    .body(Map.of("error", e.getClass().getSimpleName() + ": " + e.getMessage()));
        }
    }

    // Simple cache entry class
    static class CachedUrl {
        String url;
        long timestamp;

        CachedUrl(String url) {
            this.url = url;
            this.timestamp = System.currentTimeMillis();
        }

        boolean isExpired() {
            return System.currentTimeMillis() - timestamp > CACHE_EXPIRY_MS;
        }
    }
}
