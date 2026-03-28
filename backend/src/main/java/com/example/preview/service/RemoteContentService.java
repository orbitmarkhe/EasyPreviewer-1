package com.example.preview.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class RemoteContentService {

    private final String rewriteHost;
    private final String rewriteScheme;
    private final Integer rewritePort;

    public RemoteContentService(
            @Value("${preview.remote.rewrite-host:127.0.0.1}") String rewriteHost,
            @Value("${preview.remote.rewrite-scheme:http}") String rewriteScheme,
            @Value("${preview.remote.rewrite-port:}") String rewritePort
    ) {
        this.rewriteHost = blankToNull(rewriteHost);
        this.rewriteScheme = blankToNull(rewriteScheme);
        this.rewritePort = parsePort(rewritePort);
    }

    public void validateUrl(String sourceUrl) {
        URI uri = URI.create(sourceUrl);
        String scheme = uri.getScheme();
        if (scheme == null || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))) {
            throw new IllegalArgumentException("preview.invalid.url");
        }
    }

    public InputStream openStream(String sourceUrl) throws Exception {
        return new URL(normalizeFetchUrl(sourceUrl)).openStream();
    }

    public Path downloadToTempFile(String sourceUrl, String fileName) throws Exception {
        String suffix = fileName.contains(".")
                ? fileName.substring(fileName.lastIndexOf('.'))
                : ".bin";
        Path tempFile = Files.createTempFile("preview-src-", suffix);
        try (InputStream inputStream = openStream(sourceUrl)) {
            Files.copy(inputStream, tempFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        return tempFile;
    }

    String normalizeFetchUrl(String sourceUrl) {
        try {
            URI uri = URI.create(sourceUrl);
            String scheme = rewriteScheme != null ? rewriteScheme : uri.getScheme();
            String host = rewriteHost != null ? rewriteHost : uri.getHost();
            int port = rewritePort != null ? rewritePort : uri.getPort();
            URI normalized = new URI(
                    scheme,
                    uri.getUserInfo(),
                    host,
                    port,
                    uri.getPath(),
                    uri.getQuery(),
                    uri.getFragment()
            );
            return normalized.toASCIIString();
        } catch (Exception exception) {
            throw new IllegalArgumentException("preview.invalid.url", exception);
        }
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }

    private static Integer parsePort(String value) {
        String normalized = blankToNull(value);
        if (normalized == null) {
            return null;
        }
        return Integer.parseInt(normalized);
    }
}
