package tn.esprit.mrgarita.reviews.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.reviews.dto.CriterionRequest;
import tn.esprit.mrgarita.reviews.dto.CriterionResponse;
import tn.esprit.mrgarita.reviews.entity.Criterion;
import tn.esprit.mrgarita.reviews.exception.ApiException;
import tn.esprit.mrgarita.reviews.repository.CriterionRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CriterionServiceImpl implements CriterionService {

    private final CriterionRepository criterionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<CriterionResponse> findActive() {
        return criterionRepository.findByActiveTrueOrderByNameAsc().stream().map(CriterionServiceImpl::toResponse).toList();
    }

    @Override
    @Transactional
    public CriterionResponse create(CriterionRequest request) {
        String name = request.name().trim();
        if (criterionRepository.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("Criterion '" + name + "' already exists");
        }
        return toResponse(criterionRepository.save(new Criterion(name)));
    }

    @Override
    @Transactional
    public void createIfMissing(String name) {
        if (!criterionRepository.existsByNameIgnoreCase(name)) {
            criterionRepository.save(new Criterion(name));
        }
    }

    @Override
    @Transactional
    public void disable(Long id) {
        Criterion criterion = criterionRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Criterion " + id + " not found"));
        criterion.setActive(false);
    }

    private static CriterionResponse toResponse(Criterion c) {
        return new CriterionResponse(c.getId(), c.getName(), c.isActive());
    }
}
