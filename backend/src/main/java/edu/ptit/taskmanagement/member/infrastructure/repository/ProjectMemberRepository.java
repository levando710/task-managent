package edu.ptit.taskmanagement.member.infrastructure.repository;

import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMemberId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, ProjectMemberId> {
    Optional<ProjectMember> findByProjectIdAndUserId(Long projectId, Long userId);

    @Query("""
            select member
            from ProjectMember member
            join fetch member.project project
            where member.user.id = :userId
            order by project.createdAt desc, project.id desc
            """)
    List<ProjectMember> findAllWithProjectByUserId(@Param("userId") Long userId);

    void deleteAllByProjectId(Long projectId);
}
