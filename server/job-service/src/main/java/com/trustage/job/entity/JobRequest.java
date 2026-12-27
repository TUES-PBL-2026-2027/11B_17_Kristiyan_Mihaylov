package com.trustage.job.entity;

import com.trustage.job.entity.enums.JobRequestStatus;
import com.trustage.job.entity.enums.ServiceType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "job_requests")
@Getter
@Setter
public class JobRequest {

    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_id", nullable = false)
    private Long clientId;

    @Column(name = "client_name", nullable = false, length = 201)
    private String clientName;

    @Column(name = "client_phone", nullable = false, length = 20)
    private String clientPhone;

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    @Column(name = "worker_id", nullable = false)
    private Long workerId;

    @Column(name = "inspection_at", nullable = false)
    private Instant inspectionAt;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "description", nullable = false, length = 2000)
    private String description;

    @Column(name = "service_type", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private ServiceType serviceType;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "address", nullable = false)
    private String address;

    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private JobRequestStatus jobRequestStatus = JobRequestStatus.OPEN;

    @Column(name = "desired_deadline", nullable = false)
    private LocalDate desiredDeadline;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    @UpdateTimestamp
    private Instant updatedAt;
}
