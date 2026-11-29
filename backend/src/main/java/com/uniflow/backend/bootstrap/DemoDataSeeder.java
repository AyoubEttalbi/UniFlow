package com.uniflow.backend.bootstrap;

import com.uniflow.backend.academic.domain.AcademicYear;
import com.uniflow.backend.academic.domain.Enrollment;
import com.uniflow.backend.academic.domain.Module;
import com.uniflow.backend.academic.domain.ModuleStatus;
import com.uniflow.backend.academic.domain.Semester;
import com.uniflow.backend.academic.infrastructure.AcademicYearRepository;
import com.uniflow.backend.academic.infrastructure.EnrollmentRepository;
import com.uniflow.backend.academic.infrastructure.ModuleRepository;
import com.uniflow.backend.academic.infrastructure.SemesterRepository;
import com.uniflow.backend.activity.domain.Activity;
import com.uniflow.backend.activity.domain.ActivityStatus;
import com.uniflow.backend.activity.domain.ActivityType;
import com.uniflow.backend.activity.infrastructure.ActivityRepository;
import com.uniflow.backend.common.storage.StorageService;
import com.uniflow.backend.common.storage.StoredFile;
import com.uniflow.backend.group.domain.GroupMember;
import com.uniflow.backend.group.domain.GroupRole;
import com.uniflow.backend.group.domain.GroupStatus;
import com.uniflow.backend.group.domain.ProjectGroup;
import com.uniflow.backend.group.domain.SubmissionStatus;
import com.uniflow.backend.group.domain.SubmissionVersion;
import com.uniflow.backend.group.domain.Task;
import com.uniflow.backend.group.domain.TaskStatus;
import com.uniflow.backend.group.domain.TaskSubmission;
import com.uniflow.backend.group.infrastructure.GroupMemberRepository;
import com.uniflow.backend.group.infrastructure.ProjectGroupRepository;
import com.uniflow.backend.group.infrastructure.SubmissionVersionRepository;
import com.uniflow.backend.group.infrastructure.TaskRepository;
import com.uniflow.backend.group.infrastructure.TaskSubmissionRepository;
import com.uniflow.backend.identity.domain.Role;
import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.infrastructure.RoleRepository;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.backend.notification.domain.Notification;
import com.uniflow.backend.notification.infrastructure.NotificationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Component
public class DemoDataSeeder {

    private static final String YEAR_LABEL = "2026-2027";
    private static final String PROJECT_TITLE = "Demo Project — Team Delivery";

    private final AcademicYearRepository yearRepository;
    private final SemesterRepository semesterRepository;
    private final ModuleRepository moduleRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ActivityRepository activityRepository;
    private final ProjectGroupRepository groupRepository;
    private final GroupMemberRepository memberRepository;
    private final TaskRepository taskRepository;
    private final TaskSubmissionRepository submissionRepository;
    private final SubmissionVersionRepository versionRepository;
    private final NotificationRepository notificationRepository;
    private final StorageService storageService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Value("${app.demo.enabled:false}")
    private boolean enabled;

    @Value("${app.demo.password:Demo1234!}")
    private String demoPassword;

    private volatile boolean ready;

    public boolean isReady() {
        return ready;
    }

    public DemoDataSeeder(
            AcademicYearRepository yearRepository,
            SemesterRepository semesterRepository,
            ModuleRepository moduleRepository,
            EnrollmentRepository enrollmentRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            ActivityRepository activityRepository,
            ProjectGroupRepository groupRepository,
            GroupMemberRepository memberRepository,
            TaskRepository taskRepository,
            TaskSubmissionRepository submissionRepository,
            SubmissionVersionRepository versionRepository,
            NotificationRepository notificationRepository,
            StorageService storageService,
            PasswordEncoder passwordEncoder,
            Clock clock
    ) {
        this.yearRepository = yearRepository;
        this.semesterRepository = semesterRepository;
        this.moduleRepository = moduleRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.activityRepository = activityRepository;
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.taskRepository = taskRepository;
        this.submissionRepository = submissionRepository;
        this.versionRepository = versionRepository;
        this.notificationRepository = notificationRepository;
        this.storageService = storageService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public void seed(UUID schoolId, UUID adminId) {
        if (!enabled) {
            ready = true;
            return;
        }
        if (yearRepository.findBySchoolIdAndLabel(schoolId, YEAR_LABEL).isPresent()) {
            ready = true;
            return;
        }
        Instant now = clock.instant();
        Role teacherRole = roleRepository.findByCode("TEACHER").orElseThrow();
        Role studentRole = roleRepository.findByCode("STUDENT").orElseThrow();

        User teacherA = ensureUser(schoolId, "demo.teacher@uniflow.edu", teacherRole, "Amina", "Teacher");
        User teacherB = ensureUser(schoolId, "demo.teacher2@uniflow.edu", teacherRole, "Karim", "Teacher");
        List<User> students = new ArrayList<>();
        for (int index = 1; index <= 24; index++) {
            students.add(ensureUser(schoolId, String.format("demo.student%02d@uniflow.edu", index),
                    studentRole, "Student", String.format("%02d", index)));
        }

        AcademicYear year = yearRepository.save(new AcademicYear(
                schoolId, YEAR_LABEL, LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30), true));
        Semester semester = semesterRepository.save(new Semester(
                year.getId(), (short) 5, LocalDate.of(2027, 1, 4), LocalDate.of(2027, 5, 28), true));
        List<Module> modules = List.of(
                createModule(schoolId, semester, "DEMO401", "Distributed Systems", teacherA),
                createModule(schoolId, semester, "DEMO402", "Database Systems", teacherA),
                createModule(schoolId, semester, "DEMO403", "Applied AI", teacherB),
                createModule(schoolId, semester, "DEMO404", "Secure Software", teacherB)
        );
        Module projectModule = modules.get(0);

        for (User student : students) {
            enroll(projectModule, student);
        }
        for (int index = 1; index < students.size(); index++) {
            enroll(modules.get(index % modules.size()), students.get(index));
        }

        Activity project = createActivity(schoolId, projectModule, ActivityType.PROJECT, PROJECT_TITLE,
                12, 40, now, 14, adminId);
        createActivity(schoolId, projectModule, ActivityType.COURSE, "Distributed Systems — Lectures",
                2, 10, now, 4, teacherA.getId());
        createActivity(schoolId, projectModule, ActivityType.TD, "Concurrency TD",
                3, 20, now, 7, teacherA.getId());
        createActivity(schoolId, projectModule, ActivityType.EXAM, "Distributed Systems Exam",
                4, 30, now, 21, teacherA.getId());
        createActivity(schoolId, modules.get(1), ActivityType.TP, "Indexing TP",
                6, 50, now, 10, teacherA.getId());
        createActivity(schoolId, modules.get(2), ActivityType.COURSE, "Applied AI Lectures",
                8, 60, now, 12, teacherB.getId());
        createActivity(schoolId, modules.get(3), ActivityType.TD, "Threat Modeling TD",
                5, 40, now, 16, teacherB.getId());

        for (int index = 0; index < 8; index++) {
            createGroup(schoolId, project, teacherA.getId(), students.get(index),
                    students.subList(8, 24), index, now);
        }

        Notification welcome = notificationRepository.saveAndFlush(new Notification(
                schoolId, students.get(0).getId(), project.getId(), "ACTIVITY_PUBLISHED",
                "New project: " + PROJECT_TITLE,
                "DEMO401 — Demo project is ready.", "{\"activityId\":\"" + project.getId()
                        + "\",\"moduleId\":\"" + projectModule.getId() + "\"}",
                "demo-activity-published:" + project.getId(), now, now, null));
        notificationRepository.saveAndFlush(new Notification(
                schoolId, students.get(0).getId(), null, "DEADLINE_SOON",
                "Deadline in 48h: Concurrency TD", "DEMO401 — TD is due soon.",
                "{\"activityId\":\"" + activityRepository.findAllByModuleIdInAndStatusOrderByDueAtAsc(
                        List.of(projectModule.getId()), ActivityStatus.PUBLISHED).stream()
                        .filter(activity -> activity.getType() == ActivityType.TD)
                        .findFirst().orElse(project).getId() + "\"}",
                "demo-deadline:" + welcome.getId(), now, now, null));
    }

    private User ensureUser(UUID schoolId, String email, Role role, String firstName, String lastName) {
        User existing = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (existing != null) {
            if (!existing.getSchoolId().equals(schoolId)) {
                throw new IllegalStateException("Demo account " + email + " belongs to another school");
            }
            return existing;
        }
        User user = new User(schoolId, email, passwordEncoder.encode(demoPassword), firstName, lastName);
        user.addRole(role);
        return userRepository.save(user);
    }

    private Module createModule(UUID schoolId, Semester semester, String code, String name, User teacher) {
        Module module = new Module(schoolId, semester.getId(), code, name, "Demo module: " + name,
                (short) 6, teacher.getId());
        module.setStatus(ModuleStatus.ACTIVE);
        return moduleRepository.save(module);
    }

    private void enroll(Module module, User student) {
        if (!enrollmentRepository.existsByModuleIdAndStudentIdAndStatus(
                module.getId(), student.getId(), com.uniflow.backend.academic.domain.EnrollmentStatus.ACTIVE)) {
            enrollmentRepository.save(new Enrollment(module.getId(), student.getId()));
        }
    }

    private Activity createActivity(UUID schoolId, Module module, ActivityType type, String title,
                                    int hours, int weight, Instant now, int dueInDays, UUID createdBy) {
        Activity activity = new Activity(
                schoolId, module.getId(), type, title, "Demo activity",
                now, now.plus(java.time.Duration.ofDays(dueInDays)),
                BigDecimal.valueOf(hours), BigDecimal.valueOf(weight), null,
                type == ActivityType.PROJECT, type == ActivityType.PROJECT ? (short) 5 : null, createdBy);
        activity.setStatus(ActivityStatus.PUBLISHED);
        return activityRepository.save(activity);
    }

    private void createGroup(UUID schoolId, Activity project, UUID createdBy, User leader,
                             List<User> candidates, int index, Instant now) {
        char letter = (char) ('A' + index);
        String name = "Demo Group " + letter;
        ProjectGroup group = new ProjectGroup(schoolId, project.getId(), name,
                "DEMO" + letter + schoolId.toString().substring(0, 4).toUpperCase() + "7K9Q",
                now.plus(java.time.Duration.ofDays(30)), createdBy);
        group.setStatus(GroupStatus.ACTIVE);
        group.touch(now);
        group = groupRepository.save(group);
        if (index == 2) {
            group.touch(now.minus(java.time.Duration.ofDays(21)));
            groupRepository.save(group);
        }

        GroupMember leaderMember = memberRepository.save(new GroupMember(
                group.getId(), project.getId(), leader.getId(), GroupRole.LEADER, now));
        List<UUID> memberIds = new ArrayList<>();
        memberIds.add(leaderMember.getId());
        for (int memberIndex = 0; memberIndex < 2; memberIndex++) {
            User member = candidates.get(index * 2 + memberIndex);
            memberIds.add(memberRepository.save(new GroupMember(
                    group.getId(), project.getId(), member.getId(), GroupRole.MEMBER, now)).getId());
        }

        int firstProgress = index == 2 ? 25 : 100;
        int secondProgress = index == 2 ? 0 : (index % 3 == 0 ? 100 : 60);
        int thirdProgress = index == 2 ? 0 : (index % 2 == 0 ? 20 : 10);
        createTask(group, "Requirements", "Requirements baseline", 20, 4, TaskStatus.COMPLETED,
                firstProgress, index == 0 ? memberIds.get(1) : memberIds.get(0), now);
        Task implementation = createTask(group, "Implementation", "Core implementation", 40, 12,
                secondProgress == 100 ? TaskStatus.COMPLETED : TaskStatus.IN_PROGRESS,
                secondProgress, memberIds.get(0), now);
        createTask(group, "Testing", "Integration tests", 25, 6, TaskStatus.IN_PROGRESS,
                thirdProgress, memberIds.get(0), now);
        Task delivery = new Task(group.getId(), "Delivery", "Final demo", BigDecimal.valueOf(15),
                BigDecimal.valueOf(3), now.plus(java.time.Duration.ofDays(7)), true, null,
                group.getCreatedBy());
        delivery.update("Delivery", "Final demo", null, TaskStatus.PENDING, 0, BigDecimal.valueOf(15),
                BigDecimal.valueOf(3), delivery.getDueAt(), true, null, now);
        taskRepository.save(delivery);

        if (index <= 1) {
            implementation.update("Implementation", "Core implementation", memberIds.get(0),
                    TaskStatus.SUBMITTED, secondProgress, BigDecimal.valueOf(40), BigDecimal.valueOf(12),
                    implementation.getDueAt(), true, null, now);
            taskRepository.save(implementation);
            createSubmission(implementation, leader, createdBy, index, now);
        }
        if (index == 2) {
            Task requirements = taskRepository.findAllByGroupIdOrderByCreatedAtAsc(group.getId()).stream()
                    .filter(task -> "Requirements".equals(task.getTitle()))
                    .findFirst().orElseThrow();
            requirements.update("Requirements", "Requirements baseline", memberIds.get(0),
                    TaskStatus.IN_PROGRESS, 25, BigDecimal.valueOf(20), BigDecimal.valueOf(4),
                    now.minus(java.time.Duration.ofDays(2)), true, null, now);
            taskRepository.save(requirements);
        }
        ready = true;
    }

    private Task createTask(ProjectGroup group, String title, String description, int weight, int hours,
                            TaskStatus status, int progress, UUID assignee, Instant now) {
        Task task = new Task(group.getId(), title, description, BigDecimal.valueOf(weight),
                BigDecimal.valueOf(hours), now.plus(java.time.Duration.ofDays(7)), true, null,
                group.getCreatedBy());
        task.update(title, description, assignee, status, progress, BigDecimal.valueOf(weight),
                BigDecimal.valueOf(hours), task.getDueAt(), true, null, now);
        return taskRepository.save(task);
    }

    private void createSubmission(Task task, User student, UUID reviewer, int index, Instant now) {
        if (submissionRepository.findByTaskId(task.getId()).isPresent()) {
            return;
        }
        byte[] content = ("UniFlow demo submission — " + task.getTitle() + "\n").getBytes(StandardCharsets.UTF_8);
        StoredFile stored = storageService.store("demo-submissions", content);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != TransactionSynchronization.STATUS_COMMITTED) {
                        storageService.delete(stored.storageKey());
                    }
                }
            });
        }
        TaskSubmission submission = submissionRepository.saveAndFlush(new TaskSubmission(task.getId(), student.getId()));
        submission.submit(1, now);
        if (index == 0) {
            submission.review(SubmissionStatus.UNDER_REVIEW, reviewer, now.plusSeconds(60));
        }
        submission = submissionRepository.saveAndFlush(submission);
        versionRepository.save(new SubmissionVersion(
                submission.getId(), 1, "demo-submission-" + (index + 1) + ".txt", stored.storageKey(),
                "text/plain", stored.sizeBytes(), checksum(content), "Demo submission", student.getId(), now));
    }

    private String checksum(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }
}
