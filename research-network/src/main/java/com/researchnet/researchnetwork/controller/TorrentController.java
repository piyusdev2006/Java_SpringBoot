package com.researchnet.researchnetwork.controller;

import com.researchnet.researchnetwork.dto.TorrentDownloadRequest;
import com.researchnet.researchnetwork.service.TorrentEngineService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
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
            @Valid @RequestBody TorrentDownloadRequest request,
            Principal principal) {
        return torrentService.download(request.magnetLink(), principal.getName());
    }

    @GetMapping("/torrents")
    public Map<String, Object> getAllTorrents(Principal principal) {
        return torrentService.getAllTorrents(principal.getName());
    }

    @GetMapping("/torrents/{infoHash}")
    public Map<String, Object> getTorrent(
            @PathVariable String infoHash,
            Principal principal) {
        return torrentService.getTorrent(infoHash, principal.getName());
    }

    @PostMapping("/torrents/{infoHash}/pause")
    public Map<String, Object> pauseTorrent(
            @PathVariable String infoHash,
            Principal principal) {
        return torrentService.pauseTorrent(infoHash, principal.getName());
    }

    @PostMapping("/torrents/{infoHash}/resume")
    public Map<String, Object> resumeTorrent(
            @PathVariable String infoHash,
            Principal principal) {
        return torrentService.resumeTorrent(infoHash, principal.getName());
    }

    @DeleteMapping("/torrents/{infoHash}")
    public Map<String, Object> removeTorrent(
            @PathVariable String infoHash,
            Principal principal) {
        return torrentService.removeTorrent(infoHash, principal.getName());
    }
}
