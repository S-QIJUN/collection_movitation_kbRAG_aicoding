package com.liuyin.kb.service;

import com.liuyin.kb.domain.NodeType;
import com.liuyin.kb.domain.TreeNode;
import com.liuyin.kb.repository.TreeNodeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RootInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RootInitializer.class);

    private final TreeNodeRepository treeNodeRepository;

    public RootInitializer(TreeNodeRepository treeNodeRepository) {
        this.treeNodeRepository = treeNodeRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (treeNodeRepository.findFirstByNodeType(NodeType.ROOT).isPresent()) {
            return;
        }
        TreeNode root = treeNodeRepository.save(new TreeNode("我的收藏", null, NodeType.ROOT));
        log.info("Created default summary root node: id={}", root.getId());
    }
}
