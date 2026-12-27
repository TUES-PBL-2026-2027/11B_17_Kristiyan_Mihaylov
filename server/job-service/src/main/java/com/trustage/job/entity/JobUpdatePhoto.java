package com.trustage.job.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "job_update_photos")
@Getter
@Setter
public class JobUpdatePhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_update_id", nullable = false)
    private JobUpdate jobUpdate;

    @Column(name = "file_name", nullable = false, unique = true, length = 100)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;
}
