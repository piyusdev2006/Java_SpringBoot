
package com.researchnet.researchnetwork.repository;

import com.researchnet.researchnetwork.entity.TorrentRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TorrentRecordRepository
        extends JpaRepository<TorrentRecord, String> {
}
