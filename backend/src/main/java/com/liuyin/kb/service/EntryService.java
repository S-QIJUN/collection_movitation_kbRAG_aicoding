package com.liuyin.kb.service;

import com.liuyin.kb.domain.CollectionEntry;
import com.liuyin.kb.domain.EntryStatus;
import com.liuyin.kb.domain.NodeType;
import com.liuyin.kb.domain.TreeNode;
import com.liuyin.kb.dto.CreateEntryRequest;
import com.liuyin.kb.dto.TreeNodeDto;
import com.liuyin.kb.dto.UpdateEntryRequest;
import com.liuyin.kb.exception.ApiException;
import com.liuyin.kb.repository.CollectionEntryRepository;
import com.liuyin.kb.repository.TreeNodeRepository;
import com.liuyin.kb.service.embedding.EntryContentChangedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EntryService {

    private final CollectionEntryRepository entryRepository;
    private final TreeNodeRepository treeNodeRepository;
    private final TreeService treeService;
    private final ApplicationEventPublisher eventPublisher;

    public EntryService(CollectionEntryRepository entryRepository,
                        TreeNodeRepository treeNodeRepository,
                        TreeService treeService,
                        ApplicationEventPublisher eventPublisher) {
        this.entryRepository = entryRepository;
        this.treeNodeRepository = treeNodeRepository;
        this.treeService = treeService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public TreeNodeDto create(CreateEntryRequest request) {
        TreeNode purpose = treeService.requirePurpose(request.parentId());

        String title = TextUtils.required(request.title(), "标题", 120);
        String platform = TextUtils.required(request.platform(), "平台", 40);
        String url = TextUtils.normalizeUrl(request.url());
        String description = TextUtils.optional(request.description(), 500);
        String whySaved = TextUtils.normalizeWhySaved(request.whySaved());

        CollectionEntry entry = entryRepository.save(
                new CollectionEntry(url, title, description, platform, whySaved));
        TreeNode leaf = new TreeNode(TextUtils.truncate(title, 80), purpose, NodeType.LEAF);
        leaf.setEntry(entry);
        leaf = treeNodeRepository.save(leaf);
        eventPublisher.publishEvent(new EntryContentChangedEvent(entry.getId()));
        return treeService.toLeafDto(leaf);
    }

    @Transactional
    public TreeNodeDto update(Long entryId, UpdateEntryRequest request) {
        TreeNode leaf = requireLeaf(entryId);
        CollectionEntry entry = leaf.getEntry();

        String title = TextUtils.required(request.title(), "标题", 120);
        entry.setTitle(title);
        entry.setPlatform(TextUtils.required(request.platform(), "平台", 40));
        entry.setUrl(TextUtils.normalizeUrl(request.url()));
        entry.setDescription(TextUtils.optional(request.description(), 500));
        entry.setWhySaved(TextUtils.normalizeWhySaved(request.whySaved()));
        leaf.setName(TextUtils.truncate(title, 80));

        entryRepository.saveAndFlush(entry);
        leaf = treeNodeRepository.saveAndFlush(leaf);
        eventPublisher.publishEvent(new EntryContentChangedEvent(entry.getId()));
        return treeService.toLeafDto(leaf);
    }

    @Transactional
    public TreeNodeDto updateStatus(Long entryId, EntryStatus status) {
        if (status == null) {
            throw ApiException.badRequest("VALIDATION_ERROR", "状态不能为空");
        }
        TreeNode leaf = requireLeaf(entryId);
        leaf.getEntry().setStatus(status);
        entryRepository.saveAndFlush(leaf.getEntry());
        eventPublisher.publishEvent(new EntryContentChangedEvent(entryId));
        return treeService.toLeafDto(leaf);
    }

    @Transactional(readOnly = true)
    public TreeNode requireLeaf(Long entryId) {
        TreeNode leaf = treeNodeRepository.findByEntryIdAndNodeType(entryId, NodeType.LEAF)
                .orElseThrow(() -> ApiException.notFound("收藏条目不存在"));
        if (leaf.getEntry() == null) {
            throw new IllegalStateException("叶子节点缺少收藏条目: nodeId=" + leaf.getId());
        }
        return leaf;
    }
}
