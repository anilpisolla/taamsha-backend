package com.taamsha.service;

import com.taamsha.dto.request.HistoryRequest;
import com.taamsha.dto.response.HistoryResponse;
import com.taamsha.exception.ResourceNotFoundException;
import com.taamsha.model.VillageHistory;
import com.taamsha.model.enums.ContentStatus;
import com.taamsha.model.enums.HistoryEra;
import com.taamsha.repository.UserRepository;
import com.taamsha.repository.VillageHistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class VillageHistoryService {

    private final VillageHistoryRepository historyRepository;
    private final UserRepository           userRepository;

    public VillageHistoryService(VillageHistoryRepository historyRepository,
                                 UserRepository userRepository) {
        this.historyRepository = historyRepository;
        this.userRepository    = userRepository;
    }

    // ── Public: full timeline for landing page ────────────────
    public List<HistoryResponse.Summary> getTimeline() {
        return historyRepository
                .findByStatusOrderByEraAscSortOrderAsc(ContentStatus.PUBLISHED)
                .stream()
                .map(HistoryResponse.Summary::from)
                .toList();
    }

    // ── Public: featured entries for hero carousel ────────────
    public List<HistoryResponse.Summary> getFeatured() {
        return historyRepository
                .findByFeaturedTrueAndStatusOrderBySortOrderAsc(ContentStatus.PUBLISHED)
                .stream()
                .map(HistoryResponse.Summary::from)
                .toList();
    }

    // ── Public: entries by era ────────────────────────────────
    public List<HistoryResponse.Summary> getByEra(HistoryEra era) {
        return historyRepository
                .findByEraAndStatusOrderBySortOrder(era, ContentStatus.PUBLISHED)
                .stream()
                .map(HistoryResponse.Summary::from)
                .toList();
    }

    // ── Public: full detail of one entry (increments view) ────
    @Transactional
    public HistoryResponse getById(UUID id) {
        VillageHistory h = historyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VillageHistory", "id", id));

        if (h.getStatus() != ContentStatus.PUBLISHED) {
            throw new ResourceNotFoundException("VillageHistory", "id", id);
        }

        historyRepository.incrementViewCount(id);
        return HistoryResponse.from(h);
    }

    // ── Public: search ────────────────────────────────────────
    public List<HistoryResponse.Summary> search(String query) {
        return historyRepository
                .searchPublished(ContentStatus.PUBLISHED, query)
                .stream()
                .map(HistoryResponse.Summary::from)
                .toList();
    }

    // ── Admin: paginated list ─────────────────────────────────
    public Page<HistoryResponse> listAll(int page, int size) {
        return historyRepository
                .findAll(PageRequest.of(page, size))
                .map(HistoryResponse::from);
    }

    // ── Admin: create ─────────────────────────────────────────
    @Transactional
    public HistoryResponse create(HistoryRequest.CreateOrUpdate req, UUID authorId) {
        VillageHistory h = new VillageHistory();
        mapToEntity(req, h);

        userRepository.findById(authorId).ifPresent(h::setAuthoredBy);

        return HistoryResponse.from(historyRepository.save(h));
    }

    // ── Admin: update ─────────────────────────────────────────
    @Transactional
    public HistoryResponse update(UUID id, HistoryRequest.CreateOrUpdate req) {
        VillageHistory h = historyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VillageHistory", "id", id));
        mapToEntity(req, h);
        return HistoryResponse.from(historyRepository.save(h));
    }

    // ── Admin: publish ────────────────────────────────────────
    @Transactional
    public HistoryResponse publish(UUID id) {
        VillageHistory h = historyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VillageHistory", "id", id));
        h.publish();
        return HistoryResponse.from(historyRepository.save(h));
    }

    // ── Admin: delete ─────────────────────────────────────────
    @Transactional
    public void delete(UUID id) {
        if (!historyRepository.existsById(id)) {
            throw new ResourceNotFoundException("VillageHistory", "id", id);
        }
        historyRepository.deleteById(id);
    }

    // ── Private mapper ────────────────────────────────────────
    private void mapToEntity(HistoryRequest.CreateOrUpdate req, VillageHistory h) {
        h.setEra(req.era());
        h.setSortOrder(req.sortOrder());
        h.setTitleTe(req.titleTe());
        h.setTitleEn(req.titleEn());
        h.setSummaryTe(req.summaryTe());
        h.setSummaryEn(req.summaryEn());
        h.setBodyTe(req.bodyTe());
        h.setBodyEn(req.bodyEn());
        h.setFeaturedImage(req.featuredImage());
        h.setImageCaption(req.imageCaption());
        h.setApproximateYear(req.approximateYear());
        h.setSources(req.sources());
        h.setTags(req.tags());
        h.setFeatured(req.featured());
    }
}
