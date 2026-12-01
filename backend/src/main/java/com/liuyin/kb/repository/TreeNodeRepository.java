package com.liuyin.kb.repository;

import java.util.List;
import java.util.Optional;

import com.liuyin.kb.domain.EntryStatus;
import com.liuyin.kb.domain.NodeType;
import com.liuyin.kb.domain.TreeNode;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TreeNodeRepository extends JpaRepository<TreeNode, Long> {

    Optional<TreeNode> findFirstByNodeType(NodeType nodeType);

    @EntityGraph(attributePaths = "entry")
    List<TreeNode> findByParentIdOrderByCreatedAtAscIdAsc(Long parentId);

    long countByNodeType(NodeType nodeType);

    @EntityGraph(attributePaths = {"entry", "parent"})
    Optional<TreeNode> findByEntryIdAndNodeType(Long entryId, NodeType nodeType);

    @EntityGraph(attributePaths = {"entry", "parent"})
    List<TreeNode> findByNodeTypeOrderByCreatedAtAscIdAsc(NodeType nodeType);

    @Query("""
            select n from TreeNode n
            join fetch n.entry e
            join fetch n.parent p
            where n.nodeType = :nodeType and e.status = :status
            order by e.updatedAt desc
            """)
    List<TreeNode> findLeavesByEntryStatus(
            @Param("nodeType") NodeType nodeType,
            @Param("status") EntryStatus status);
}
