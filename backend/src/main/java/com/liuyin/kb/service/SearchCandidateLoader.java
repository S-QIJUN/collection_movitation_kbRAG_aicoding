package com.liuyin.kb.service;

import java.util.List;

import com.liuyin.kb.domain.EntryStatus;
import com.liuyin.kb.domain.NodeType;
import com.liuyin.kb.domain.TreeNode;
import com.liuyin.kb.repository.TreeNodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SearchCandidateLoader {

    private final TreeNodeRepository treeNodeRepository;
    private final TreeService treeService;

    public SearchCandidateLoader(TreeNodeRepository treeNodeRepository, TreeService treeService) {
        this.treeNodeRepository = treeNodeRepository;
        this.treeService = treeService;
    }

    @Transactional(readOnly = true)
    public Snapshot loadActive() {
        String rootName = treeService.requireRoot().getName();
        List<SearchCandidate> candidates = treeNodeRepository
                .findLeavesByEntryStatus(NodeType.LEAF, EntryStatus.ACTIVE)
                .stream()
                .map(this::toCandidate)
                .toList();
        return new Snapshot(rootName, candidates);
    }

    private SearchCandidate toCandidate(TreeNode leaf) {
        TreeNode purpose = leaf.getParent();
        return new SearchCandidate(
                leaf.getId(),
                leaf.getEntry().getId(),
                leaf.getEntry().getTitle(),
                leaf.getEntry().getDescription(),
                leaf.getEntry().getPlatform(),
                leaf.getEntry().getWhySaved(),
                purpose.getId(),
                purpose.getName());
    }

    public record Snapshot(String rootName, List<SearchCandidate> candidates) {
    }
}
