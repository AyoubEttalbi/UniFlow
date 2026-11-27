package com.uniflow.backend.academic.application;

import com.uniflow.backend.academic.domain.AcademicYear;
import com.uniflow.backend.academic.domain.Semester;
import com.uniflow.backend.academic.infrastructure.AcademicYearRepository;
import com.uniflow.backend.academic.infrastructure.SemesterRepository;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.shared.dto.AcademicYearResponse;
import com.uniflow.shared.dto.CreateAcademicYearRequest;
import com.uniflow.shared.dto.CreateSemesterRequest;
import com.uniflow.shared.dto.SemesterResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AcademicStructureService {

    private final AcademicYearRepository academicYearRepository;
    private final SemesterRepository semesterRepository;

    public AcademicStructureService(
            AcademicYearRepository academicYearRepository,
            SemesterRepository semesterRepository
    ) {
        this.academicYearRepository = academicYearRepository;
        this.semesterRepository = semesterRepository;
    }

    @Transactional
    public AcademicYearResponse createAcademicYear(UUID schoolId, CreateAcademicYearRequest request) {
        if (request.startsOn() == null || request.endsOn() == null || !request.endsOn().isAfter(request.startsOn())) {
            throw ApiException.badRequest("INVALID_DATES", "Academic year end date must be after start date");
        }

        if (academicYearRepository.findBySchoolIdAndLabel(schoolId, request.label()).isPresent()) {
            throw ApiException.conflict("DUPLICATE_ACADEMIC_YEAR", "Academic year with this label already exists");
        }

        if (request.isCurrent()) {
            academicYearRepository.findBySchoolIdAndIsCurrentTrue(schoolId).ifPresent(curr -> {
                curr.setCurrent(false);
                academicYearRepository.save(curr);
            });
        }

        AcademicYear year = new AcademicYear(
                schoolId,
                request.label(),
                request.startsOn(),
                request.endsOn(),
                request.isCurrent()
        );
        year = academicYearRepository.save(year);
        return toYearResponse(year);
    }

    @Transactional(readOnly = true)
    public List<AcademicYearResponse> listAcademicYears(UUID schoolId) {
        return academicYearRepository.findAllBySchoolIdOrderByStartsOnDesc(schoolId).stream()
                .map(this::toYearResponse)
                .toList();
    }

    @Transactional
    public SemesterResponse createSemester(UUID schoolId, UUID academicYearId, CreateSemesterRequest request) {
        AcademicYear year = academicYearRepository.findById(academicYearId)
                .filter(y -> y.getSchoolId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("ACADEMIC_YEAR_NOT_FOUND", "Academic year not found"));

        if (request.startsOn() == null || request.endsOn() == null || !request.endsOn().isAfter(request.startsOn())) {
            throw ApiException.badRequest("INVALID_DATES", "Semester end date must be after start date");
        }

        if (request.number() < 1 || request.number() > 6) {
            throw ApiException.badRequest("INVALID_SEMESTER_NUMBER", "Semester number must be between 1 and 6");
        }

        if (semesterRepository.findByAcademicYearIdAndNumber(academicYearId, (short) request.number()).isPresent()) {
            throw ApiException.conflict("DUPLICATE_SEMESTER", "Semester number already exists in this academic year");
        }

        Semester semester = new Semester(
                academicYearId,
                (short) request.number(),
                request.startsOn(),
                request.endsOn(),
                request.isCurrent()
        );
        semester = semesterRepository.save(semester);
        return toSemesterResponse(semester);
    }

    @Transactional(readOnly = true)
    public List<SemesterResponse> listSemesters(UUID schoolId, UUID academicYearId) {
        AcademicYear year = academicYearRepository.findById(academicYearId)
                .filter(y -> y.getSchoolId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("ACADEMIC_YEAR_NOT_FOUND", "Academic year not found"));

        return semesterRepository.findAllByAcademicYearIdOrderByNumberAsc(year.getId()).stream()
                .map(this::toSemesterResponse)
                .toList();
    }

    private AcademicYearResponse toYearResponse(AcademicYear year) {
        return new AcademicYearResponse(
                year.getId(),
                year.getSchoolId(),
                year.getLabel(),
                year.getStartsOn(),
                year.getEndsOn(),
                year.isCurrent()
        );
    }

    private SemesterResponse toSemesterResponse(Semester semester) {
        return new SemesterResponse(
                semester.getId(),
                semester.getAcademicYearId(),
                semester.getNumber(),
                semester.getStartsOn(),
                semester.getEndsOn(),
                semester.isCurrent()
        );
    }
}
