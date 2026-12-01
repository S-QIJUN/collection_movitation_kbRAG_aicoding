package com.liuyin.kb.repository;

import com.liuyin.kb.domain.CollectionEntry;
import com.liuyin.kb.domain.EntryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollectionEntryRepository extends JpaRepository<CollectionEntry, Long> {

    long countByStatus(EntryStatus status);
}
