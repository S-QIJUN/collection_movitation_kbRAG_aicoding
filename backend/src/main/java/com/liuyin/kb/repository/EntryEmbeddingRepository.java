package com.liuyin.kb.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.liuyin.kb.domain.EntryEmbedding;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntryEmbeddingRepository extends JpaRepository<EntryEmbedding, Long> {

    Optional<EntryEmbedding> findByEntryId(Long entryId);

    List<EntryEmbedding> findAllByEntryIdIn(Collection<Long> entryIds);

    long countByModelAndDimensions(String model, int dimensions);
}
