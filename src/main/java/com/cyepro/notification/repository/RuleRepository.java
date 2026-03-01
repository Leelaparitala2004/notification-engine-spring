package com.cyepro.notification.repository;

import com.cyepro.notification.model.Rule;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RuleRepository extends MongoRepository<Rule, String> {
    List<Rule> findByIsActiveTrueOrderByPriorityDesc();
    List<Rule> findAllByOrderByPriorityDesc(); // Add this line
}