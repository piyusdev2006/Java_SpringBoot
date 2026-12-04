package com.researchnet.researchnetwork.controller;

import com.researchnet.researchnetwork.dto.TorrentDownloadRequest;
import com.researchnet.researchnetwork.service.TorrentEngineService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class TorrentController {

    private final TorrentEngineService torrentService;

    public TorrentController(TorrentEngineService torrentService) {
        this.torrentService = torrentService;
    }

    @GetMapping("/torrent/status")
    public Map<String, Object> status() {
        return torrentService.getStatus();
    }

    @PostMapping("/torrents")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, Object> download(
            @Valid @RequestBody TorrentDownloadRequest request) {
        return torrentService.download(request.magnetLink());
    }

    @GetMapping("/torrents")
    public Map<String, Object> getAllTorrents() {
        return torrentService.getAllTorrents();
    }

    @GetMapping("/torrents/{infoHash}")
    public Map<String, Object> getTorrent(
            @PathVariable String infoHash) {
        return torrentService.getTorrent(infoHash);
    }

    @PostMapping("/torrents/{infoHash}/pause")
    public Map<String, Object> pauseTorrent(
            @PathVariable String infoHash) {
        return torrentService.pauseTorrent(infoHash);
    }

    @PostMapping("/torrents/{infoHash}/resume")
    public Map<String, Object> resumeTorrent(
            @PathVariable String infoHash) {
        return torrentService.resumeTorrent(infoHash);
    }

    @DeleteMapping("/torrents/{infoHash}")
    public Map<String, Object> removeTorrent(
            @PathVariable String infoHash) {
        return torrentService.removeTorrent(infoHash);
    }
}
