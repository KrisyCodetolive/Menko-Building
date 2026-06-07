package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.BonLivraison;
import com.menko.building.domain.model.LigneBonLivraison;
import com.menko.building.domain.port.out.BonLivraisonRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.StatutLivraison;
import com.menko.building.domain.valueobject.Unite;
import com.menko.building.infrastructure.persistence.entity.BonLivraisonEntity;
import com.menko.building.infrastructure.persistence.entity.LigneBonLivraisonEntity;
import com.menko.building.infrastructure.persistence.repository.BonLivraisonJpaRepository;
import com.menko.building.infrastructure.persistence.repository.LigneBonLivraisonJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class BonLivraisonRepositoryAdapter implements BonLivraisonRepositoryPort {

    private final BonLivraisonJpaRepository   bonJpaRepository;
    private final LigneBonLivraisonJpaRepository ligneJpaRepository;
    private final JdbcTemplate                jdbcTemplate;

    @Override
    @Transactional(readOnly = true)
    public Optional<BonLivraison> findById(Long id) {
        return bonJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<BonLivraison> findByProject(Long projectId, StatutLivraison statut,
                                                   PageRequest domainPage) {
        org.springframework.data.domain.PageRequest pageable =
                org.springframework.data.domain.PageRequest.of(
                        domainPage.page(), domainPage.size(),
                        Sort.by("dateLivraisonPrevue").descending());
        String statutStr = statut != null ? statut.name() : null;
        Page<BonLivraisonEntity> page = bonJpaRepository.findByProject(projectId, statutStr, pageable);
        return new PageResult<>(
                page.getContent().stream().map(this::toDomain).toList(),
                page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(),
                page.isFirst(), page.isLast());
    }

    @Override
    @Transactional(readOnly = true)
    public List<LigneBonLivraison> findLignesByBonId(Long bonLivraisonId) {
        return ligneJpaRepository.findByBonLivraisonIdOrderByIdAsc(bonLivraisonId)
                .stream().map(this::ligneToDomain).toList();
    }

    @Override
    @Transactional
    public BonLivraison save(BonLivraison bon) {
        BonLivraisonEntity entity;
        if (bon.getId() != null) {
            entity = bonJpaRepository.findById(bon.getId())
                    .orElseThrow(() -> new IllegalStateException("Bon de livraison introuvable : " + bon.getId()));
        } else {
            entity = new BonLivraisonEntity();
            entity.setCreatedAt(Instant.now());
        }
        entity.setProjectId(bon.getProjectId());
        entity.setFournisseurId(bon.getFournisseurId());
        entity.setNumero(bon.getNumero());
        entity.setDateLivraisonPrevue(bon.getDateLivraisonPrevue());
        entity.setDateLivraisonReelle(bon.getDateLivraisonReelle());
        entity.setStatut(bon.getStatut().name());
        entity.setNotes(bon.getNotes());
        entity.setCreatedBy(bon.getCreatedBy());
        entity.setUpdatedAt(Instant.now());
        return toDomain(bonJpaRepository.save(entity));
    }

    @Override
    @Transactional
    public LigneBonLivraison saveLigne(LigneBonLivraison ligne) {
        LigneBonLivraisonEntity entity;
        if (ligne.getId() != null) {
            entity = ligneJpaRepository.findById(ligne.getId())
                    .orElseThrow(() -> new IllegalStateException("Ligne introuvable : " + ligne.getId()));
        } else {
            entity = new LigneBonLivraisonEntity();
            entity.setCreatedAt(Instant.now());
        }
        entity.setBonLivraisonId(ligne.getBonLivraisonId());
        entity.setMateriauId(ligne.getMateriauId());
        entity.setReferenceMateriau(ligne.getReferenceMateriau());
        entity.setDescription(ligne.getDescription());
        entity.setQuantite(ligne.getQuantite());
        entity.setUnite(ligne.getUnite() != null ? ligne.getUnite().name() : Unite.U.name());
        entity.setQuantiteRecue(ligne.getQuantiteRecue());
        return ligneToDomain(ligneJpaRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        bonJpaRepository.deleteById(id);
    }

    @Override
    @Transactional
    public void deleteLigneById(Long ligneId) {
        ligneJpaRepository.deleteById(ligneId);
    }

    @Override
    public String generateNumero() {
        Long seq = jdbcTemplate.queryForObject("SELECT NEXTVAL('bl_number_seq')", Long.class);
        return String.format("BL-%d-%04d", Year.now().getValue(), seq);
    }

    private BonLivraison toDomain(BonLivraisonEntity e) {
        return BonLivraison.builder()
                .id(e.getId())
                .projectId(e.getProjectId())
                .fournisseurId(e.getFournisseurId())
                .numero(e.getNumero())
                .dateLivraisonPrevue(e.getDateLivraisonPrevue())
                .dateLivraisonReelle(e.getDateLivraisonReelle())
                .statut(StatutLivraison.valueOf(e.getStatut()))
                .notes(e.getNotes())
                .createdBy(e.getCreatedBy())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    private LigneBonLivraison ligneToDomain(LigneBonLivraisonEntity e) {
        return LigneBonLivraison.builder()
                .id(e.getId())
                .bonLivraisonId(e.getBonLivraisonId())
                .materiauId(e.getMateriauId())
                .referenceMateriau(e.getReferenceMateriau())
                .description(e.getDescription())
                .quantite(e.getQuantite())
                .unite(e.getUnite() != null ? Unite.valueOf(e.getUnite()) : null)
                .quantiteRecue(e.getQuantiteRecue())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
