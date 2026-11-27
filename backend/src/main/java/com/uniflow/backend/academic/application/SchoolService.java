package com.uniflow.backend.academic.application;

import java.util.UUID;

public interface SchoolService {
    UUID getOrCreateDefaultSchool(String code, String name, String timezone);
    boolean existsById(UUID schoolId);
}
