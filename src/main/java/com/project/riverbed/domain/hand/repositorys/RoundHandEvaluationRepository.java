package com.project.riverbed.domain.hand.repositorys;

import com.project.riverbed.domain.hand.entitys.RoundHandEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RoundHandEvaluationRepository extends JpaRepository<RoundHandEvaluation, UUID> {
}
