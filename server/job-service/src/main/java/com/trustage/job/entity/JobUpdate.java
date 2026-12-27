package com.trustage.job.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "job_updates")
@Getter
@Setter
public class JobUpdate {

    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Column(name = "author_id", nullable = false)
    private Long authorId;

    @Column(name = "comment", nullable = false, length = 1000)
    private String comment;

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "jobUpdate", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<JobUpdatePhoto> photos = new ArrayList<>();

    @Column(name = "late", nullable = false)
    private boolean late;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    private Instant createdAt;
}