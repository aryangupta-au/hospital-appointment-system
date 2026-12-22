package com.aryangupta.hospital.repository;

import com.aryangupta.hospital.model.WaitingListEntry;
import java.util.List;
import java.util.Optional;

public interface WaitingListRepository {
    WaitingListEntry save(WaitingListEntry entry);
    Optional<WaitingListEntry> findById(long id);
    List<WaitingListEntry> findAll();
}
