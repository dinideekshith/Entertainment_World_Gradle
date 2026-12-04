package in.sp.main.controller;

import in.sp.main.entity.ActingRequirement;
import in.sp.main.entity.CastingCompany;
import in.sp.main.entity.CastingProject;
import in.sp.main.repository.ActingRequirementRepository;
import in.sp.main.repository.CastingProjectRepository;
import in.sp.main.repository.ProjectApplicationRepository;
import in.sp.main.service.CastingMediaJsonHelper;
import in.sp.main.service.FileStorageService;
import in.sp.main.service.NotificationService;
import in.sp.main.service.SessionAuthHelper;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Manages multiple Acting Requirements (character roles) per Movie Project.
 * Published requirements automatically reflect in the User / Artist Dashboard.
 */
@RestController
@RequestMapping("/api/dashboard")
public class CastingRequirementsController {

    private final ActingRequirementRepository reqRepo;
    private final CastingProjectRepository projectRepo;
    private final ProjectApplicationRepository appRepo;
    private final FileStorageService fileStorage;
    private final CastingMediaJsonHelper mediaJsonHelper;
    private final NotificationService notificationService;
    private final SessionAuthHelper authHelper;

    public CastingRequirementsController(
            ActingRequirementRepository reqRepo,
            CastingProjectRepository projectRepo,
            ProjectApplicationRepository appRepo,
            FileStorageService fileStorage,
            CastingMediaJsonHelper mediaJsonHelper,
            NotificationService notificationService,
            SessionAuthHelper authHelper
    ) {
        this.reqRepo = reqRepo;
        this.projectRepo = projectRepo;
        this.appRepo = appRepo;
        this.fileStorage = fileStorage;
        this.mediaJsonHelper = mediaJsonHelper;
        this.notificationService = notificationService;
        this.authHelper = authHelper;
    }

    @GetMapping("/requirements")
    @Transactional(readOnly = true)
    public ResponseEntity<?> listAllRequirements(
            @RequestParam(value = "projectId", required = false) Long projectId,
            @RequestParam(value = "status", required = false) String status,
            HttpSession session
    ) {
        CastingCompany company = authHelper.requirePaidDashboardCompany(session);
        List<ActingRequirement> rows = projectId != null
                ? reqRepo.findByProjectIdOrderByIdDesc(projectId).stream()
                        .filter(r -> company.getId().equals(r.getCompanyId()))
                        .toList()
                : reqRepo.findByCompanyIdOrderByIdDesc(company.getId());

        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            String st = status.trim();
            rows = rows.stream().filter(r -> st.equalsIgnoreCase(r.getStatus())).toList();
        }
        return ResponseEntity.ok(rows.stream().map(this::toRequirementMap).toList());
    }

    @GetMapping("/projects/{projectId}/requirements")
    @Transactional(readOnly = true)
    public ResponseEntity<?> listByProject(@PathVariable Long projectId, HttpSession session) {
        CastingCompany company = authHelper.requirePaidDashboardCompany(session);
        projectRepo.findByIdAndCompanyId(projectId, company.getId())
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        return ResponseEntity.ok(reqRepo.findByProjectIdOrderByIdDesc(projectId).stream()
                .map(this::toRequirementMap)
                .toList());
    }

    @PostMapping(value = "/projects/{projectId}/requirements", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> createRequirementJson(
            @PathVariable Long projectId,
            @RequestBody Map<String, Object> body,
            HttpSession session
    ) {
        CastingCompany company = authHelper.requirePaidDashboardCompany(session);
        CastingProject project = projectRepo.findByIdAndCompanyId(projectId, company.getId())
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        ActingRequirement saved = saveRequirementFromFields(company, project, null, body, null);
        return ResponseEntity.status(HttpStatus.CREATED).body(toRequirementMap(saved));
    }

    @PostMapping(value = "/projects/{projectId}/requirements", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createRequirementMultipart(
            @PathVariable Long projectId,
            @RequestParam Map<String, String> params,
            @RequestParam(value = "referenceFiles", required = false) MultipartFile[] referenceFiles,
            HttpSession session
    ) {
        CastingCompany company = authHelper.requirePaidDashboardCompany(session);
        CastingProject project = projectRepo.findByIdAndCompanyId(projectId, company.getId())
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        ActingRequirement saved = saveRequirementFromFields(company, project, null, new LinkedHashMap<>(params), referenceFiles);
        return ResponseEntity.status(HttpStatus.CREATED).body(toRequirementMap(saved));
    }

    @PutMapping("/requirements/{id}")
    public ResponseEntity<?> updateRequirement(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            HttpSession session
    ) {
        CastingCompany company = authHelper.requirePaidDashboardCompany(session);
        ActingRequirement existing = reqRepo.findByIdAndCompanyId(id, company.getId())
                .orElseThrow(() -> new IllegalArgumentException("Acting requirement not found"));
        ActingRequirement saved = saveRequirementFromFields(company, existing.getProject(), existing, body, null);
        return ResponseEntity.ok(toRequirementMap(saved));
    }

    @PostMapping(value = "/requirements/{id}/materials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadMaterials(
            @PathVariable Long id,
            @RequestParam("files") MultipartFile[] files,
            HttpSession session
    ) {
        CastingCompany company = authHelper.requirePaidDashboardCompany(session);
        ActingRequirement existing = reqRepo.findByIdAndCompanyId(id, company.getId())
                .orElseThrow(() -> new IllegalArgumentException("Acting requirement not found"));
        List<String> current = new ArrayList<>(mediaJsonHelper.parsePhotos(existing.getReferenceMaterialPathsJson()));
        if (files != null) {
            for (MultipartFile f : files) {
                if (f != null && !f.isEmpty()) {
                    current.add(fileStorage.store(f, "projects"));
                }
            }
        }
        existing.setReferenceMaterialPathsJson(mediaJsonHelper.toPhotosJson(current));
        existing.setUpdatedAt(LocalDateTime.now());
        return ResponseEntity.ok(toRequirementMap(reqRepo.save(existing)));
    }

    @PatchMapping("/requirements/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            HttpSession session
    ) {
        CastingCompany company = authHelper.requirePaidDashboardCompany(session);
        ActingRequirement existing = reqRepo.findByIdAndCompanyId(id, company.getId())
                .orElseThrow(() -> new IllegalArgumentException("Acting requirement not found"));
        String next = body.getOrDefault("status", "PUBLISHED").trim().toUpperCase(Locale.ROOT);
        if (!Set.of("DRAFT", "PUBLISHED", "CLOSED").contains(next)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Status must be DRAFT, PUBLISHED, or CLOSED."));
        }
        existing.setStatus(next);
        existing.setUpdatedAt(LocalDateTime.now());
        return ResponseEntity.ok(toRequirementMap(reqRepo.save(existing)));
    }

    @DeleteMapping("/requirements/{id}")
    public ResponseEntity<?> deleteRequirement(@PathVariable Long id, HttpSession session) {
        CastingCompany company = authHelper.requirePaidDashboardCompany(session);
        ActingRequirement existing = reqRepo.findByIdAndCompanyId(id, company.getId())
                .orElseThrow(() -> new IllegalArgumentException("Acting requirement not found"));
        reqRepo.delete(existing);
        return ResponseEntity.ok(Map.of("deleted", true));
    }

    private ActingRequirement saveRequirementFromFields(
            CastingCompany company,
            CastingProject project,
            ActingRequirement target,
            Map<String, Object> body,
            MultipartFile[] referenceFiles
    ) {
        ActingRequirement req = target != null ? target : new ActingRequirement();
        String charName = str(body.get("characterName"));
        if (target == null && charName.isBlank()) {
            throw new IllegalArgumentException("Character / role name is required.");
        }
        if (!charName.isBlank()) req.setCharacterName(charName);
        if (body.containsKey("roleTitle") || target == null) {
            String rt = str(body.get("roleTitle"));
            req.setRoleTitle(rt.isBlank() ? req.getCharacterName() : rt);
        }
        if (body.containsKey("genderPreference") || target == null) {
            req.setGenderPreference(nonBlank(str(body.get("genderPreference")), "Any"));
        }
        if (body.containsKey("ageMin") && !str(body.get("ageMin")).isBlank()) {
            req.setAgeMin(Integer.parseInt(str(body.get("ageMin"))));
        }
        if (body.containsKey("ageMax") && !str(body.get("ageMax")).isBlank()) {
            req.setAgeMax(Integer.parseInt(str(body.get("ageMax"))));
        }
        if (body.containsKey("language") || target == null) {
            req.setLanguage(nonBlank(str(body.get("language")), nonBlank(project.getProjectLanguage(), "Hindi")));
        }
        if (body.containsKey("actingExperience") || target == null) {
            req.setActingExperience(nonBlank(str(body.get("actingExperience")), "Any"));
        }
        if (body.containsKey("requiredSkills")) req.setRequiredSkills(str(body.get("requiredSkills")));
        if (body.containsKey("location") || target == null) {
            req.setLocation(nonBlank(str(body.get("location")), nonBlank(project.getLocation(), company.getCity())));
        }
        if (body.containsKey("remuneration") && !str(body.get("remuneration")).isBlank()) {
            req.setRemuneration(new BigDecimal(str(body.get("remuneration")).replace(",", "")));
        }
        if (body.containsKey("remunerationBasis") || target == null) {
            req.setRemunerationBasis(nonBlank(str(body.get("remunerationBasis")), "Per project"));
        }
        if (body.containsKey("artistsRequiredCount") && !str(body.get("artistsRequiredCount")).isBlank()) {
            req.setArtistsRequiredCount(Math.max(1, Integer.parseInt(str(body.get("artistsRequiredCount")))));
        }
        if (body.containsKey("applicationDeadline") && !str(body.get("applicationDeadline")).isBlank()) {
            req.setApplicationDeadline(LocalDate.parse(str(body.get("applicationDeadline"))));
        }
        if (body.containsKey("description")) req.setDescription(str(body.get("description")));
        if (body.containsKey("status")) {
            String st = str(body.get("status")).toUpperCase(Locale.ROOT);
            if (Set.of("DRAFT", "PUBLISHED", "CLOSED").contains(st)) req.setStatus(st);
        } else if (target == null) {
            req.setStatus("PUBLISHED");
        }

        if (referenceFiles != null && referenceFiles.length > 0) {
            List<String> paths = new ArrayList<>(mediaJsonHelper.parsePhotos(req.getReferenceMaterialPathsJson()));
            for (MultipartFile f : referenceFiles) {
                if (f != null && !f.isEmpty()) paths.add(fileStorage.store(f, "projects"));
            }
            req.setReferenceMaterialPathsJson(mediaJsonHelper.toPhotosJson(paths));
        }

        req.setProject(project);
        req.setCompanyId(company.getId());
        if (req.getCreatedAt() == null) req.setCreatedAt(LocalDateTime.now());
        req.setUpdatedAt(LocalDateTime.now());

        ActingRequirement saved = reqRepo.save(req);
        if (target == null && "PUBLISHED".equalsIgnoreCase(saved.getStatus())) {
            notificationService.notifyCompany(company.getId(), company.getCompanyEmail(),
                    "Acting Requirement Published",
                    "Role '" + saved.getCharacterName() + "' for '" + project.getProjectTitle() + "' is now live on the Artist Dashboard.");
        }
        return saved;
    }

    private Map<String, Object> toRequirementMap(ActingRequirement r) {
        CastingProject p = r.getProject();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("projectId", p != null ? p.getId() : null);
        m.put("projectTitle", p != null ? p.getProjectTitle() : "");
        m.put("companyId", r.getCompanyId());
        m.put("characterName", r.getCharacterName());
        m.put("roleTitle", nonBlank(r.getRoleTitle(), r.getCharacterName()));
        m.put("genderPreference", r.getGenderPreference());
        m.put("ageMin", r.getAgeMin());
        m.put("ageMax", r.getAgeMax());
        m.put("language", r.getLanguage());
        m.put("actingExperience", r.getActingExperience());
        m.put("requiredSkills", nonBlank(r.getRequiredSkills(), ""));
        m.put("location", nonBlank(r.getLocation(), ""));
        m.put("remuneration", r.getRemuneration());
        m.put("remunerationBasis", r.getRemunerationBasis());
        m.put("artistsRequiredCount", r.getArtistsRequiredCount());
        m.put("applicationDeadline", r.getApplicationDeadline() != null ? r.getApplicationDeadline().toString() : "");
        m.put("referenceMaterials", mediaJsonHelper.parsePhotos(r.getReferenceMaterialPathsJson()));
        m.put("description", nonBlank(r.getDescription(), ""));
        m.put("status", r.getStatus());
        m.put("applicationsCount", appRepo.countByActingRequirementId(r.getId()));
        m.put("createdAt", r.getCreatedAt() != null ? r.getCreatedAt().toString() : "");
        return m;
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
    private static String nonBlank(String v, String fb) { return (v != null && !v.isBlank()) ? v : fb; }
}
