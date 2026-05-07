package com.soundwave.extractor;

import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;

public class DownloaderImpl extends Downloader {

    private static DownloaderImpl instance;

    public static DownloaderImpl getInstance() {
        if (instance == null) {
            instance = new DownloaderImpl();
        }
        return instance;
    }

    @Override
    public Response execute(Request request) throws IOException, ReCaptchaException {
        HttpURLConnection connection = (HttpURLConnection) new URL(request.url()).openConnection();
        connection.setRequestMethod(request.httpMethod());
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);

        // Set headers
        connection.setRequestProperty("User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
        for (Map.Entry<String, List<String>> entry : request.headers().entrySet()) {
            for (String value : entry.getValue()) {
                connection.setRequestProperty(entry.getKey(), value);
            }
        }

        // Write body if present
        if (request.dataToSend() != null) {
            connection.setDoOutput(true);
            connection.getOutputStream().write(request.dataToSend());
        }

        int responseCode = connection.getResponseCode();

        if (responseCode == 429) throw new ReCaptchaException("Rate limited", request.url());

        // Read response
        byte[] responseBody = connection.getInputStream().readAllBytes();
        Map<String, List<String>> responseHeaders = connection.getHeaderFields();

        return new Response(responseCode, connection.getResponseMessage(),
                responseHeaders, new String(responseBody), request.url());
    }
}
