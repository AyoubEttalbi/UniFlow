package com.uniflow.backend.academic.application;

import com.uniflow.backend.academic.domain.School;
import com.uniflow.backend.academic.infrastructure.SchoolRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class DefaultSchoolService implements SchoolService {

    private final SchoolRepository schoolRepository;

    public DefaultSchoolService(SchoolRepository schoolRepository) {
        this.schoolRepository = schoolRepository;
    }

    @Override
    @Transactional
    public UUID getOrCreateDefaultSchool(String code, String name, String timezone) {
        return schoolRepository.findByCode(code)
                .map(School::getId)
                .orElseGet(() -> schoolRepository.save(new School(code, name, timezone)).getId());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID schoolId) {
        return schoolRepository.existsById(schoolId);
    }
}
