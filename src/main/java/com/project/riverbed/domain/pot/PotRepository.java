package com.project.riverbed.domain.pot;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PotRepository extends JpaRepository<Pot, UUID> {
}