package edu.ptit.taskmanagement.project.infrastructure.repository;

import edu.ptit.taskmanagement.project.domain.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {
}
