package com.researchnet.researchnetwork.exception;

public class TorrentNotFoundException extends RuntimeException {

    public TorrentNotFoundException(String message) {
        super(message);
    }
}