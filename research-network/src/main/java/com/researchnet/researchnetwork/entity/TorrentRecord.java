package com.researchnet.researchnetwork.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "torrent_records")
public class TorrentRecord {

    @Id
    @Column(length = 40)
    private String infoHash;

    @Column(length = 2000, nullable = false)
    private String magnetLink;

    @Column(length = 1000)
    private String downloadDirectory;

    @Column(length = 200)
    private String ownerUsername;

    private LocalDateTime createdAt;

    protected TorrentRecord() {
    }

    public TorrentRecord(
            String infoHash,
            String magnetLink,
            String downloadDirectory) {
        this(infoHash, magnetLink, downloadDirectory, null);
    }

    public TorrentRecord(
            String infoHash,
            String magnetLink,
            String downloadDirectory,
            String ownerUsername) {
        this.infoHash = infoHash;
        this.magnetLink = magnetLink;
        this.downloadDirectory = downloadDirectory;
        this.ownerUsername = ownerUsername;
        this.createdAt = LocalDateTime.now();
    }

    public String getInfoHash() {
        return infoHash;
    }

    public String getMagnetLink() {
        return magnetLink;
    }

    public String getDownloadDirectory() {
        return downloadDirectory;
    }

    public String getOwnerUsername() {
        return ownerUsername;
    }

    public void setOwnerUsername(String ownerUsername) {
        this.ownerUsername = ownerUsername;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}