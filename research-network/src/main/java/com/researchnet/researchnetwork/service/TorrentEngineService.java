
package com.researchnet.researchnetwork.service;

import com.researchnet.researchnetwork.engine.TorrentEngineManager;
import com.researchnet.researchnetwork.entity.TorrentRecord;
import com.researchnet.researchnetwork.exception.TorrentConflictException;
import com.researchnet.researchnetwork.exception.TorrentNotFoundException;
import com.researchnet.researchnetwork.repository.TorrentRecordRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TorrentEngineService {

    private static final Logger logger =
            LoggerFactory.getLogger(TorrentEngineService.class);

    private static final Pattern BTIH_PATTERN = Pattern.compile(
            "(?:^|[?&])xt=urn:btih:([a-f0-9]{40}|[a-z2-7]{32})(?:&|$)",
            Pattern.CASE_INSENSITIVE
    );

    private final TorrentEngineManager engineManager;
    private final TorrentRecordRepository repository;
    private final Path downloadPath;
    private final Path torrentFilePath;
    private final String primaryUsername;

    public TorrentEngineService(
            TorrentEngineManager engineManager,
            TorrentRecordRepository repository,
            @Value("${research-network.download-dir:downloads}")
                String downloadDirectory,
                @Value("${research-network.torrent-file:}")
                String torrentFile,
                @Value("${research-network.security.username:}")
                String primaryUsername
    ) {
        this.engineManager = engineManager;
        this.repository = repository;
        this.downloadPath = Path.of(downloadDirectory)
                .toAbsolutePath()
                .normalize();
            this.torrentFilePath = torrentFile.isBlank()
                ? null
                : Path.of(torrentFile).toAbsolutePath().normalize();
        this.primaryUsername = primaryUsername;
    }

    @PostConstruct
    public void restoreTorrents() {
        for (TorrentRecord record : repository.findAll()) {
            try {
                if (record.getOwnerUsername() == null
                        || record.getOwnerUsername().isBlank()) {
                    record.setOwnerUsername(primaryUsername);
                    repository.save(record);
                }
            File saveDirectory =
                Path.of(record.getDownloadDirectory()).toFile();
            boolean localMetadataAvailable = torrentFilePath != null
                && engineManager.torrentFileMatches(
                torrentFilePath.toFile(),
                record.getInfoHash());

            if (localMetadataAvailable) {
                engineManager.downloadTorrentFile(
                    torrentFilePath.toFile(),
                    record.getInfoHash(),
                    saveDirectory
                );
                } else if (!engineManager.isTorrentActive(record.getInfoHash())) {
                engineManager.download(record.getMagnetLink(), saveDirectory);
            }

                logger.info("Restored torrent {}", record.getInfoHash());
            } catch (RuntimeException exception) {
                logger.error(
                    "Could not restore torrent {}",
                    record.getInfoHash(),
                    exception
                );
            }
        }
    }

    public Map<String, Object> download(String magnetLink, String ownerUsername) {
        requireUsername(ownerUsername);
        if (magnetLink == null ||
                !magnetLink.startsWith("magnet:?")) {
            throw new IllegalArgumentException(
                    "A valid magnet link is required"
            );
        }

        Matcher matcher = BTIH_PATTERN.matcher(magnetLink);

        if (!matcher.find()) {
            throw new IllegalArgumentException(
                "A valid hexadecimal or Base32 BTIH info hash is required"
            );
        }

        String encodedHash = matcher.group(1);
        String hash = encodedHash.length() == 32
            ? decodeBase32InfoHash(encodedHash)
            : encodedHash.toLowerCase();

        TorrentRecord existing = repository.findById(hash).orElse(null);

        if (existing != null) {
            if (!Objects.equals(existing.getOwnerUsername(), ownerUsername)) {
                throw new TorrentNotFoundException(
                        "Torrent was not found: " + hash
                );
            }
            throw new TorrentConflictException(
                "Torrent is already registered: " + hash
            );
        }

        engineManager.download(magnetLink, downloadPath.toFile());

        repository.save(new TorrentRecord(
            hash,
            magnetLink,
            downloadPath.toString(),
            ownerUsername
        ));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("infoHash", hash);
        response.put("message", "Torrent download request accepted");
        response.put("downloadDirectory", downloadPath.toString());
        response.put("statusUrl", "/api/torrents/" + hash);

        return response;
    }

    private String decodeBase32InfoHash(String encodedHash) {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
        String hexAlphabet = "0123456789abcdef";
        StringBuilder decodedHash = new StringBuilder(40);
        int buffer = 0;
        int bitsAvailable = 0;

        for (int index = 0; index < encodedHash.length(); index++) {
            int value = alphabet.indexOf(
                    Character.toUpperCase(encodedHash.charAt(index)));
            buffer = (buffer << 5) | value;
            bitsAvailable += 5;

            if (bitsAvailable >= 8) {
                bitsAvailable -= 8;
                int decodedByte = (buffer >> bitsAvailable) & 0xff;
                decodedHash.append(hexAlphabet.charAt(decodedByte >>> 4));
                decodedHash.append(hexAlphabet.charAt(decodedByte & 0x0f));
            }
        }

        return decodedHash.toString();
    }

    public Map<String, Object> getStatus() {
        return engineManager.getStatus();
    }

    public Map<String, Object> getTorrent(String infoHash, String ownerUsername) {
        String hash = normalizeInfoHash(infoHash);
        requireOwned(hash, ownerUsername);

        return engineManager.getTorrentStatus(hash);
    }

    public Map<String, Object> getAllTorrents(String ownerUsername) {
        Map<String, Object> torrents = new LinkedHashMap<>();

        for (TorrentRecord record : repository.findAll()) {
            if (!Objects.equals(record.getOwnerUsername(), ownerUsername)) {
                continue;
            }
            String hash = record.getInfoHash();

            try {
                torrents.put(hash, engineManager.getTorrentStatus(hash));
            } catch (IllegalArgumentException exception) {
                Map<String, Object> pending = new LinkedHashMap<>();
                pending.put("infoHash", hash);
                pending.put("status", "PENDING_OR_UNAVAILABLE");
                pending.put("downloadDirectory",
                        record.getDownloadDirectory());
                torrents.put(hash, pending);
            }
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("count", torrents.size());
        response.put("torrents", torrents);

        return response;
    }

    public Map<String, Object> pauseTorrent(
            String infoHash,
            String ownerUsername) {
        String hash = normalizeInfoHash(infoHash);
        requireOwned(hash, ownerUsername);
        engineManager.pauseTorrent(hash);

        return Map.of(
                "infoHash", hash,
                "action", "pause",
                "message", "Torrent pause requested"
        );
    }

    public Map<String, Object> resumeTorrent(
            String infoHash,
            String ownerUsername) {
        String hash = normalizeInfoHash(infoHash);
        requireOwned(hash, ownerUsername);
        engineManager.resumeTorrent(hash);

        return Map.of(
                "infoHash", hash,
                "action", "resume",
                "message", "Torrent resume requested"
        );
    }

    public Map<String, Object> removeTorrent(
            String infoHash,
            String ownerUsername) {
        String hash = normalizeInfoHash(infoHash);
        requireOwned(hash, ownerUsername);

        engineManager.removeTorrent(hash);
        repository.deleteById(hash);

        return Map.of(
                "infoHash", hash,
                "action", "remove",
                "message", "Torrent removed from session and registry; downloaded files are retained"
        );
    }

    private TorrentRecord requireOwned(String hash, String ownerUsername) {
        TorrentRecord record = repository.findById(hash).orElse(null);
        if (record == null
                || !Objects.equals(record.getOwnerUsername(), ownerUsername)) {
            throw new TorrentNotFoundException(
                    "Torrent was not found: " + hash
            );
        }
        return record;
    }

    private void requireUsername(String ownerUsername) {
        if (ownerUsername == null || ownerUsername.isBlank()) {
            throw new IllegalArgumentException(
                    "An authenticated owner is required"
            );
        }
    }

    private String normalizeInfoHash(String infoHash) {
        if (infoHash == null ||
                !infoHash.matches("(?i)^[a-f0-9]{40}$")) {
            throw new IllegalArgumentException(
                    "Info hash must contain exactly 40 hexadecimal characters"
            );
        }

        return infoHash.toLowerCase();
    }
}
