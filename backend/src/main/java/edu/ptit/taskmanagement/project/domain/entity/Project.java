package edu.ptit.taskmanagement.project.domain.entity;

import edu.ptit.taskmanagement.common.domain.entity.BaseTimeEntity;
import edu.ptit.taskmanagement.project.domain.rule.ProjectConstraints;
import edu.ptit.taskmanagement.user.domain.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "projects")
public class Project extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(nullable = false, length = ProjectConstraints.NAME_MAX_LENGTH)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    public Project(User createdBy, String name, String description) {
        this.createdBy = createdBy;
        this.name = name;
        this.description = description;
    }

    public void update(String name, String description) {
        this.name = name;
        this.description = description;
    }
}
