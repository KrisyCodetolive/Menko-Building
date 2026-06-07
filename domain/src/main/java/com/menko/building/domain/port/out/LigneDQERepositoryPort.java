package com.menko.building.domain.port.out;

import com.menko.building.domain.model.LigneDQE;

import java.util.List;
import java.util.Optional;

public interface LigneDQERepositoryPort {

    Optional<LigneDQE> findById(Long id);

    List<LigneDQE> findByDQEVersionId(Long dqeVersionId);

    LigneDQE save(LigneDQE ligne);

    void deleteById(Long id);

    boolean existsById(Long id);
}
