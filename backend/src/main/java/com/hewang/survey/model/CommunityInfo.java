package com.hewang.survey.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "community_info")
public class CommunityInfo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 200)
    private String address;

    @Column(name = "total_households")
    private Integer totalHouseholds;

    @Column(name = "elderly_population")
    private Integer elderlyPopulation;

    @Column(name = "create_time")
    private LocalDateTime createTime = LocalDateTime.now();
}
