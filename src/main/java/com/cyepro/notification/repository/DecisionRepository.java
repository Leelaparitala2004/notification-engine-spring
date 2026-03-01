package com.cyepro.notification.repository;

import com.cyepro.notification.model.Decision;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.Aggregation;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public interface DecisionRepository extends MongoRepository<Decision, String> {
    Page<Decision> findByUserId(String userId, Pageable pageable);
    Page<Decision> findByUserIdAndDecision(String userId, String decision, Pageable pageable);
    Optional<Decision> findByEventId(String eventId);

    @Aggregation(pipeline = {
            "{$group: {_id: '$decision', count: {$sum: 1}}}"
    })
    List<Map<String, Object>> getDecisionTotals();

    @Aggregation(pipeline = {
            "{$group: {_id: '$processingMode', count: {$sum: 1}}}"
    })
    List<Map<String, Object>> getProcessingModeTotals();

    @Aggregation(pipeline = {
            "{$match: {suppressionReason: {$ne: null}}}",
            "{$group: {_id: '$suppressionReason', count: {$sum: 1}}}"
    })
    List<Map<String, Object>> getSuppressionReasonTotals();

    @Aggregation(pipeline = {
            "{$match: {createdAt: {$gte: ?0}}}",
            "{$group: {_id: {hour: {$hour: '$createdAt'}, decision: '$decision'}, count: {$sum: 1}}}",
            "{$sort: {'_id.hour': 1}}"
    })
    List<Map<String, Object>> getHourlyTrend(LocalDateTime since);
}