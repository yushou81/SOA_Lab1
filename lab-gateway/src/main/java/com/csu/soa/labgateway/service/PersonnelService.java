package com.csu.soa.labgateway.service;

import com.csu.soa.labgateway.entity.Personnel;
import com.csu.soa.labgateway.repository.PersonnelRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PersonnelService {

    private final PersonnelRepository repository;

    public PersonnelService(PersonnelRepository repository) {
        this.repository = repository;
    }

    public List<Personnel> findAll() {
        return repository.findAll();
    }

    public Personnel findById(String userId) {
        return repository
                .findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Personnel not found: " + userId));
    }

    public Personnel create(Personnel personnel) {
        if (personnel.getCreatedAt() == null) {
            personnel.setCreatedAt(Instant.now());
        }
        return repository.save(personnel);
    }

    public Personnel update(String userId, Personnel payload) {
        Personnel existing = findById(userId);
        existing.setName(payload.getName() != null ? payload.getName() : existing.getName());
        existing.setRole(payload.getRole() != null ? payload.getRole() : existing.getRole());
        existing.setContactEmail(
                payload.getContactEmail() != null ? payload.getContactEmail() : existing.getContactEmail());
        return repository.save(existing);
    }

    public void delete(String userId) {
        Personnel existing = findById(userId);
        repository.delete(existing);
    }
}
