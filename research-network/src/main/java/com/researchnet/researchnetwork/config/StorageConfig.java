package com.researchnet.researchnetwork.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class StorageConfig {

    // Maximum total bytes across all users (0 = unlimited)
    @Value("${research-network.storage.max-total-bytes:0}")
    public long maxTotalBytes;

    // Maximum bytes per user (0 = unlimited)
    @Value("${research-network.storage.max-user-bytes:0}")
    public long maxUserBytes;

    // Retention period in days; 0 = keep downloaded files indefinitely
    @Value("${research-network.storage.retention-period-days:0}")
    public int retentionPeriodDays;
}