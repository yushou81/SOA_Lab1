package com.csu.soa.labgateway.repository;

import com.csu.soa.labgateway.entity.Personnel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonnelRepository extends JpaRepository<Personnel, String> {}
