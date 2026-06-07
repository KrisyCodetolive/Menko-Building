package com.menko.building.application.usecase;

import com.menko.building.domain.exception.FournisseurNotFoundException;
import com.menko.building.domain.model.Fournisseur;
import com.menko.building.domain.port.in.FournisseurCommandUseCase;
import com.menko.building.domain.port.in.FournisseurQueryUseCase;
import com.menko.building.domain.port.out.FournisseurRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
public class FournisseurUseCaseImpl implements FournisseurCommandUseCase, FournisseurQueryUseCase {

    private final FournisseurRepositoryPort fournisseurRepository;

    // ===== COMMAND =====

    @Override
    public Fournisseur createFournisseur(CreateFournisseurCommand command) {
        Fournisseur fournisseur = Fournisseur.builder()
                .nom(command.nom())
                .siret(command.siret())
                .email(command.email())
                .telephone(command.telephone())
                .adresse(command.adresse())
                .notes(command.notes())
                .active(true)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        return fournisseurRepository.save(fournisseur);
    }

    @Override
    public Fournisseur updateFournisseur(UpdateFournisseurCommand command) {
        Fournisseur existing = fournisseurRepository.findById(command.fournisseurId())
                .orElseThrow(() -> new FournisseurNotFoundException(command.fournisseurId()));
        Fournisseur updated = existing.toBuilder()
                .nom(command.nom())
                .siret(command.siret())
                .email(command.email())
                .telephone(command.telephone())
                .adresse(command.adresse())
                .notes(command.notes())
                .active(command.active())
                .updatedAt(Instant.now())
                .build();
        return fournisseurRepository.save(updated);
    }

    @Override
    public void deleteFournisseur(Long fournisseurId) {
        if (fournisseurRepository.findById(fournisseurId).isEmpty()) {
            throw new FournisseurNotFoundException(fournisseurId);
        }
        fournisseurRepository.deleteById(fournisseurId);
    }

    // ===== QUERY =====

    @Override
    @Transactional(readOnly = true)
    public PageResult<Fournisseur> listFournisseurs(String search, Boolean activeOnly, PageRequest pageRequest) {
        return fournisseurRepository.findAll(search, activeOnly, pageRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public Fournisseur getFournisseur(Long fournisseurId) {
        return fournisseurRepository.findById(fournisseurId)
                .orElseThrow(() -> new FournisseurNotFoundException(fournisseurId));
    }
}
