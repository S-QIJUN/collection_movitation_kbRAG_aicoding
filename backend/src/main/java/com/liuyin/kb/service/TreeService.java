package com.liuyin.kb.service;

import java.util.ArrayList;
import java.util.List;

import com.liuyin.kb.domain.CollectionEntry;
import com.liuyin.kb.domain.EntryStatus;
import com.liuyin.kb.domain.NodeType;
import com.liuyin.kb.domain.TreeNode;
import com.liuyin.kb.dto.EntryDto;
import com.liuyin.kb.dto.TreeResponse;
import com.liuyin.kb.dto.TreeStats;
import com.liuyin.kb.dto.TreeNodeDto;
import com.liuyin.kb.exception.ApiException;
import com.liuyin.kb.repository.CollectionEntryRepository;
import com.liuyin.kb.repository.TreeNodeRepository;
import com.liuyin.kb.service.embedding.PurposeRenamedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TreeService {

    private final TreeNodeRepository treeNodeRepository;
    private final CollectionEntryRepository entryRepository;
    private final ApplicationEventPublisher eventPublisher;

    public TreeService(TreeNodeRepository treeNodeRepository,
                       CollectionEntryRepository entryRepository,
                       ApplicationEventPublisher eventPublisher) {
        this.treeNodeRepository = treeNodeRepository;
        this.entryRepository = entryRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public TreeResponse getTree() {
        TreeNode root = requireRoot();
        List<TreeNodeDto> purposes = treeNodeRepository
                .findByParentIdOrderByCreatedAtAscIdAsc(root.getId())
                .stream()
                .map(this::toPurposeDto)
                .toList();

        TreeNodeDto rootDto = new TreeNodeDto(
                root.getId(),
                root.getName(),
                root.getNodeType().value(),
                null,
                null,
                purposes,
                purposes.stream().mapToInt(TreeNodeDto::leafCount).sum(),
                purposes.stream().mapToInt(TreeNodeDto::invalidLeafCount).sum(),
                root.getCreatedAt(),
                root.getUpdatedAt());

        return new TreeResponse(rootDto, getStats());
    }

    @Transactional(readOnly = true)
    public TreeStats getStats() {
        int purposeCount = (int) treeNodeRepository.countByNodeType(NodeType.PURPOSE);
        int activeCount = (int) entryRepository.countByStatus(EntryStatus.ACTIVE);
        int invalidCount = (int) entryRepository.countByStatus(EntryStatus.INVALID);
        return new TreeStats(purposeCount, activeCount + invalidCount, activeCount, invalidCount);
    }

    @Transactional
    public TreeNodeDto createPurpose(String rawName) {
        TreeNode root = requireRoot();
        String name = TextUtils.required(rawName, "父目的名称", 80);
        TreeNode purpose = treeNodeRepository.save(new TreeNode(name, root, NodeType.PURPOSE));
        return toPurposeDto(purpose);
    }

    @Transactional
    public TreeNodeDto renamePurpose(Long purposeId, String rawName) {
        TreeNode purpose = treeNodeRepository.findById(purposeId)
                .orElseThrow(() -> ApiException.notFound("父目的不存在"));
        if (purpose.getNodeType() != NodeType.PURPOSE) {
            throw ApiException.badRequest("INVALID_NODE", "该节点不是父目的节点");
        }
        purpose.setName(TextUtils.required(rawName, "父目的名称", 80));
        treeNodeRepository.saveAndFlush(purpose);
        eventPublisher.publishEvent(new PurposeRenamedEvent(purposeId));
        return toPurposeDto(purpose);
    }

    @Transactional
    public TreeNodeDto renameRoot(String rawName) {
        TreeNode root = requireRoot();
        root.setName(TextUtils.required(rawName, "总结点名称", 80));
        treeNodeRepository.saveAndFlush(root);
        return toRootDto(root);
    }

    @Transactional(readOnly = true)
    public TreeNode requirePurpose(Long purposeId) {
        TreeNode purpose = treeNodeRepository.findById(purposeId)
                .orElseThrow(() -> ApiException.notFound("父目的不存在"));
        if (purpose.getNodeType() != NodeType.PURPOSE || purpose.getParent() == null) {
            throw ApiException.badRequest("INVALID_PARENT", "只能在父目的下新增叶子节点");
        }
        return purpose;
    }

    @Transactional(readOnly = true)
    public TreeNode requireRoot() {
        return treeNodeRepository.findFirstByNodeType(NodeType.ROOT)
                .orElseThrow(() -> new IllegalStateException("总结点尚未初始化"));
    }

    public TreeNodeDto toPurposeDto(TreeNode purpose) {
        List<TreeNodeDto> leaves = treeNodeRepository
                .findByParentIdOrderByCreatedAtAscIdAsc(purpose.getId())
                .stream()
                .map(this::toLeafDto)
                .toList();
        int invalidCount = (int) leaves.stream()
                .filter(leaf -> leaf.entry() != null && "invalid".equals(leaf.entry().status()))
                .count();
        return new TreeNodeDto(
                purpose.getId(),
                purpose.getName(),
                purpose.getNodeType().value(),
                purpose.getParent() == null ? null : purpose.getParent().getId(),
                null,
                leaves,
                leaves.size(),
                invalidCount,
                purpose.getCreatedAt(),
                purpose.getUpdatedAt());
    }

    public TreeNodeDto toLeafDto(TreeNode leaf) {
        return new TreeNodeDto(
                leaf.getId(),
                leaf.getName(),
                leaf.getNodeType().value(),
                leaf.getParent() == null ? null : leaf.getParent().getId(),
                toEntryDto(leaf.getEntry()),
                List.of(),
                0,
                0,
                leaf.getCreatedAt(),
                leaf.getUpdatedAt());
    }

    public EntryDto toEntryDto(CollectionEntry entry) {
        if (entry == null) {
            return null;
        }
        return new EntryDto(
                entry.getId(),
                entry.getUrl(),
                entry.getTitle(),
                entry.getDescription(),
                entry.getPlatform(),
                entry.getWhySaved(),
                entry.getStatus().value(),
                entry.getCreatedAt(),
                entry.getUpdatedAt());
    }

    private TreeNodeDto toRootDto(TreeNode root) {
        List<TreeNodeDto> purposes = treeNodeRepository
                .findByParentIdOrderByCreatedAtAscIdAsc(root.getId())
                .stream()
                .map(this::toPurposeDto)
                .toList();
        return new TreeNodeDto(root.getId(), root.getName(), root.getNodeType().value(), null, null,
                new ArrayList<>(purposes),
                purposes.stream().mapToInt(TreeNodeDto::leafCount).sum(),
                purposes.stream().mapToInt(TreeNodeDto::invalidLeafCount).sum(),
                root.getCreatedAt(), root.getUpdatedAt());
    }
}
