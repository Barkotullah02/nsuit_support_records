package com.example.itsupport.config;

import com.example.itsupport.model.*;
import com.example.itsupport.repository.*;
import com.example.itsupport.service.RecordService;
import com.example.itsupport.service.UserService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds demo data on first run (idempotent — checks row counts before inserting).
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final AppUserRepository userRepo;
    private final SupportRecordRepository recordRepo;
    private final RecordStatusRepository statusRepo;
    private final DepartmentRepository departmentRepo;
    private final SupportTeamMemberRepository teamMemberRepo;
    private final IssueRepository issueRepo;
    private final SemesterRepository semesterRepo;
    private final RecordService recordService;
    private final UserService userService;

    public DataSeeder(AppUserRepository userRepo,
                      SupportRecordRepository recordRepo,
                      RecordStatusRepository statusRepo,
                      DepartmentRepository departmentRepo,
                      SupportTeamMemberRepository teamMemberRepo,
                      IssueRepository issueRepo,
                      SemesterRepository semesterRepo,
                      RecordService recordService,
                      UserService userService) {
        this.userRepo       = userRepo;
        this.recordRepo     = recordRepo;
        this.statusRepo     = statusRepo;
        this.departmentRepo = departmentRepo;
        this.teamMemberRepo = teamMemberRepo;
        this.issueRepo      = issueRepo;
        this.semesterRepo   = semesterRepo;
        this.recordService  = recordService;
        this.userService    = userService;
    }

    @Override
    public void run(String... args) {
        seedStatuses();
        seedUsers();
        seedDepartments();
        seedTeamMembers();
        seedIssues();
        seedSemesters();
        seedRecords();
    }

    // -------------------------------------------------------------------------

    private void seedStatuses() {
        if (statusRepo.count() > 0) return;

        createStatus("OPEN",        "Open",        "#dbeafe", "#1d4ed8", 1);
        createStatus("IN_PROGRESS", "In Progress", "#fef3c7", "#b45309", 2);
        createStatus("RESOLVED",    "Resolved",    "#dcfce7", "#15803d", 3);
        createStatus("CLOSED",      "Closed",      "#f3f4f6", "#4b5563", 4);

        System.out.println("[DataSeeder] Seeded 4 default statuses.");
    }

    private void createStatus(String code, String label, String bg, String text, int order) {
        RecordStatus s = new RecordStatus();
        s.setCode(code);
        s.setLabel(label);
        s.setBadgeBg(bg);
        s.setBadgeText(text);
        s.setSortOrder(order);
        s.setActive(true);
        statusRepo.save(s);
    }

    private void seedUsers() {
        if (userRepo.count() > 0) return;

        AppUser viewer = new AppUser();
        viewer.setUsername("viewer");
        viewer.setPassword(userService.getPasswordEncoder().encode("viewer123"));
        viewer.setFullName("Demo Viewer");
        viewer.setRole(Role.VIEWER);
        viewer.setEnabled(true);
        userRepo.save(viewer);

        AppUser creator = new AppUser();
        creator.setUsername("creator");
        creator.setPassword(userService.getPasswordEncoder().encode("creator123"));
        creator.setFullName("Demo Creator");
        creator.setRole(Role.CREATOR);
        creator.setEnabled(true);
        userRepo.save(creator);

        AppUser admin = new AppUser();
        admin.setUsername("superadmin");
        admin.setPassword(userService.getPasswordEncoder().encode("admin123"));
        admin.setFullName("Super Admin");
        admin.setRole(Role.SUPER_ADMIN);
        admin.setEnabled(true);
        userRepo.save(admin);

        System.out.println("[DataSeeder] Seeded 3 demo users.");
    }

    private void seedDepartments() {
        if (departmentRepo.count() > 0) return;

        createDepartment("IT Support", "General IT support and troubleshooting");
        createDepartment("Network Team", "Network infrastructure and connectivity");
        createDepartment("System Administration", "Server and system management");
        createDepartment("Security Team", "Cybersecurity and access control");

        System.out.println("[DataSeeder] Seeded 4 departments.");
    }

    private void createDepartment(String name, String description) {
        Department dept = new Department();
        dept.setName(name);
        dept.setDescription(description);
        dept.setActive(true);
        departmentRepo.save(dept);
    }

    private void seedTeamMembers() {
        if (teamMemberRepo.count() > 0) return;

        Department itSupport = departmentRepo.findByName("IT Support").orElse(null);
        Department network = departmentRepo.findByName("Network Team").orElse(null);
        Department sysAdmin = departmentRepo.findByName("System Administration").orElse(null);
        Department security = departmentRepo.findByName("Security Team").orElse(null);

        if (itSupport != null) {
            createTeamMember("Alex Johnson", itSupport, "+1-555-0101", "+1-555-0911", "alex.johnson@company.com");
            createTeamMember("Sarah Williams", itSupport, "+1-555-0102", "+1-555-0912", "sarah.williams@company.com");
        }
        if (network != null) {
            createTeamMember("Michael Chen", network, "+1-555-0103", "+1-555-0913", "michael.chen@company.com");
        }
        if (sysAdmin != null) {
            createTeamMember("Emma Brown", sysAdmin, "+1-555-0104", "+1-555-0914", "emma.brown@company.com");
        }
        if (security != null) {
            createTeamMember("James Martinez", security, "+1-555-0105", "+1-555-0915", "james.martinez@company.com");
        }

        System.out.println("[DataSeeder] Seeded 5 team members.");
    }

    private void createTeamMember(String name, Department dept, String contact, String emergency, String email) {
        SupportTeamMember member = new SupportTeamMember();
        member.setName(name);
        member.setDepartment(dept);
        member.setContact(contact);
        member.setEmergencyContact(emergency);
        member.setEmail(email);
        member.setActive(true);
        teamMemberRepo.save(member);
    }

    private void seedIssues() {
        if (issueRepo.count() > 0) return;

        seedIssue("Laptop won't start after Windows update");
        seedIssue("Cannot connect to VPN");
        seedIssue("Email not syncing on mobile device");
        seedIssue("Printer offline or not responding");
        seedIssue("Software license expired");
        seedIssue("Slow computer performance");
        seedIssue("Password reset required");
        seedIssue("Application crashed unexpectedly");
        seedIssue("Network connection issues");
        seedIssue("File access denied - permission error");
        seedIssue("Cannot access shared drive");
        seedIssue("Browser not loading websites");
        seedIssue("Keyboard or mouse not working");
        seedIssue("Screen display issues");
        seedIssue("Software installation failed");

        System.out.println("[DataSeeder] Seeded 15 predefined issues.");
    }

    private void seedIssue(String description) {
        Issue issue = new Issue();
        issue.setDescription(description);
        issue.setActive(true);
        issueRepo.save(issue);
    }

    // -------------------------------------------------------------------------

    private void seedSemesters() {
        if (semesterRepo.count() > 0) return;

        Semester s1 = new Semester();
        s1.setName("Semester 1 2026");
        s1.setActive(true);   // default active semester
        semesterRepo.save(s1);

        Semester s2 = new Semester();
        s2.setName("Semester 2 2026");
        s2.setActive(false);
        semesterRepo.save(s2);

        System.out.println("[DataSeeder] Seeded 2 semesters (Semester 1 2026 is active).");
    }

    private void seedRecords() {
        if (recordRepo.count() > 0) return;

        Semester activeSemester = semesterRepo.findByActiveTrue().orElse(null);

        createRecord("John Smith",    "STU-2024001", "OPEN",        "Laptop won't start after update",  "Awaiting hardware check",        activeSemester);
        createRecord("Maria Garcia",  "STU-2024002", "IN_PROGRESS", "Cannot connect to VPN",            "Checked firewall rules",         activeSemester);
        createRecord("David Okonkwo", "STU-2024003", "RESOLVED",    "Email not syncing on mobile",      "Reconfigured Exchange profile",  activeSemester);
        createRecord("Aisha Patel",   "STU-2024004", "CLOSED",      "Printer offline in room 4B",       "Replaced USB cable, resolved",   activeSemester);
        createRecord("Luc Tremblay",  "STU-2024005", "OPEN",        "Software licence expired",         "Pending procurement approval",   activeSemester);

        System.out.println("[DataSeeder] Seeded 5 sample support records.");
    }

    private void createRecord(String name, String studentId, String status,
                               String issue, String notes, Semester semester) {
        SupportRecord r = new SupportRecord();
        r.setName(name);
        r.setStudentId(studentId);
        r.setStatus(status);
        r.setIssue(issue);
        r.setNotes(notes);
        recordService.create(r, semester);
    }
}
