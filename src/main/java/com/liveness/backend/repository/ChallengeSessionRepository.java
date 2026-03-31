package com.liveness.backend.repository;

import com.liveness.backend.model.ChallengeSession;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ChallengeSessionRepository extends CrudRepository<ChallengeSession, String> {
}
