
package com.careertech.controller;

import com.careertech.model.CareerGoal;
import com.careertech.repo.CareerGoalRepository;
import com.careertech.service.GroqService;
import com.careertech.service.MarketDataService;
import com.careertech.service.FirebaseAuthService;
import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "http://127.0.0.1:5173",
    "https://career-tech-ai.vercel.app"
})
public class ApiController {

    private final GroqService ai;
    private final MarketDataService market;
    private final CareerGoalRepository goals;
    private final FirebaseAuthService firebaseAuth;

    public ApiController(
            GroqService ai,
            MarketDataService market,
            CareerGoalRepository goals,
            FirebaseAuthService firebaseAuth) {
        this.ai = ai;
        this.market = market;
        this.goals = goals;
        this.firebaseAuth = firebaseAuth;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "ok",
                "service", "CareerTech.AI API",
                "aiConfigured", ai.isConfigured()
        );
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(HttpServletRequest request) {
        CareerGoal goal = goalFor(request);

        return Map.of(
                "goal", goal,
                "aiConfigured", ai.isConfigured(),
                "jobs", market.jobs(goal.getLocation(), goal.getTargetRole())
                        .stream().limit(4).toList(),
                "news", market.news(),
                "plans", plansData()
        );
    }

    private CareerGoal defaultGoal() {
        CareerGoal g = new CareerGoal();
        g.setCurrentRole("Junior Frontend Developer");
        g.setTargetRole("Full Stack Developer");
        g.setLocation("Bengaluru, India");
        g.setExperience("1-3 years");
        g.setSkills("HTML, CSS, JavaScript, React");
        g.setSalaryRange("₹6,00,000–₹9,00,000");
        return g;
    }

    @PostMapping("/career-goal")
    public CareerGoal saveGoal(@RequestBody CareerGoal input, HttpServletRequest request) {
        String uid = requireUid(request);
        CareerGoal owned = goals.findFirstByUserId(uid).orElseGet(CareerGoal::new);
        owned.setUserId(uid);
        owned.setCurrentRole(input.getCurrentRole());
        owned.setTargetRole(input.getTargetRole());
        owned.setLocation(input.getLocation());
        owned.setExperience(input.getExperience());
        owned.setSkills(input.getSkills());
        owned.setSalaryRange(input.getSalaryRange());
        owned.setUpdatedAt(java.time.Instant.now());
        return goals.save(owned);
    }

    
    @DeleteMapping("/account")
    public Map<String, Object> deleteAccount(HttpServletRequest request) {
        FirebaseToken token = verifiedToken(request);

        Object authTimeClaim = token.getClaims().get("auth_time");
        long authTime = authTimeClaim instanceof Number
                ? ((Number) authTimeClaim).longValue() : 0L;

        if (authTime == 0L ||
                (System.currentTimeMillis() / 1000L) - authTime > 300L) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please sign in again before deleting your account."
            );
        }

        String uid = token.getUid();

        // Delete Firebase account first.
        firebaseAuth.deleteFirebaseUser(uid);

        // Delete only this user's saved career profile.
        goals.deleteByUserId(uid);

        return Map.of(
                "deleted", true,
                "message", "Account and saved career profile deleted."
        );
    }


    private CareerGoal goalFor(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || header.isBlank()) return defaultGoal();
        String uid = firebaseAuth.verify(header).getUid();
        return goals.findFirstByUserId(uid).orElseGet(this::defaultGoal);
    }

    private String requireUid(HttpServletRequest request) {
        return verifiedToken(request).getUid();
    }

    private FirebaseToken verifiedToken(HttpServletRequest request) {
        return firebaseAuth.verify(request.getHeader("Authorization"));
    }

    @PostMapping(
            value = "/analyze-resume",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public Map<String, Object> analyze(
            @RequestPart("file") MultipartFile file,
            @RequestParam(defaultValue = "Full Stack Developer")
            String targetRole) throws Exception {

        if (file.isEmpty() || file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException(
                    "Upload a PDF smaller than 5 MB."
            );
        }

        if (file.getOriginalFilename() == null
                || !file.getOriginalFilename().toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException(
                    "Only PDF files are supported."
            );
        }

        String text;

        try (var doc = Loader.loadPDF(file.getBytes())) {
            text = new PDFTextStripper().getText(doc);
        }

        if (text.isBlank()) {
            throw new IllegalArgumentException(
                    "No selectable text found. Please use a text-based PDF."
            );
        }

        String prompt =
                "You are a careful career coach. Analyze this resume for target role: "
                + targetRole
                + ". Do not invent experience or qualifications. "
                + "Return concise sections: Overall ATS compatibility estimate /100, "
                + "strengths, missing relevant keywords, skill gaps, "
                + "5 truthful improvement actions, 3 rewritten bullet examples "
                + "using only evidence in resume. State that this is an estimate, "
                + "not an actual ATS score. Resume:\n"
                + text.substring(0, Math.min(text.length(), 12000));

        String result = ai.generate(
                prompt,
                "DEMO ANALYSIS\n"
                + "ATS compatibility estimate: 68/100\n"
                + "Strengths: Clear frontend foundation; practical React experience.\n"
                + "Skill gaps: Node.js, REST API design, SQL and automated testing.\n"
                + "Actions: Add measurable project outcomes, align section headings, "
                + "include relevant skills only when supported by experience, "
                + "quantify contributions, and tailor the summary.\n"
                + "Example bullet: Built responsive React interfaces with reusable "
                + "components and accessible layouts."
        );

        return Map.of(
                "filename", file.getOriginalFilename(),
                "charactersExtracted", text.length(),
                "analysis", result,
                "extractedText", text.substring(0, Math.min(text.length(), 12000)),
                "aiPowered", ai.isConfigured()
        );
    }

    @PostMapping("/job-match")
    public Map<String, Object> match(
            @RequestBody Map<String, String> body) {

        String resume = body.getOrDefault(
                "skills", "JavaScript, React, HTML, CSS"
        );

        String jd = body.getOrDefault("description", "");

        String prompt =
                "Compare candidate skills and experience with this job description. "
                + "Candidate: " + resume
                + "\nJob description: " + jd
                + "\nReturn match estimate /100, matched skills, missing skills, "
                + "concerns and 4 truthful actions. Do not invent candidate experience.";

        String result = ai.generate(
                prompt,
                "DEMO MATCH\n"
                + "Estimated match: 72/100\n"
                + "Matched: React, JavaScript, responsive UI.\n"
                + "Potential gaps: API development, SQL, automated testing.\n"
                + "Add evidence for each skill before listing it on a resume."
        );

        return Map.of(
                "result", result,
                "aiPowered", ai.isConfigured()
        );
    }

    @PostMapping("/assistant")
    public Map<String, Object> assistant(
            @RequestBody Map<String, String> body, HttpServletRequest request) {

        String question = body.getOrDefault("message", "");

        if (question.isBlank()) {
            throw new IllegalArgumentException("Enter a question.");
        }

        CareerGoal g = goalFor(request);

        String prompt =
                "You are CareerTech.AI, a practical and honest career coach. "
                + "Profile: current role " + g.getCurrentRole()
                + ", target role " + g.getTargetRole()
                + ", skills " + g.getSkills()
                + ", location " + g.getLocation()
                + ". Answer clearly, distinguish facts from suggestions, "
                + "never invent job openings or salary data. User question: "
                + question;

        String answer = ai.generate(
                prompt,
                "I can help you plan your next career step. "
                + "Focus on building a full-stack project with a Java or Node backend, "
                + "SQL persistence, REST APIs, tests and deployment."
        );

        return Map.of(
                "answer", answer,
                "aiPowered", ai.isConfigured()
        );
    }

    @PostMapping("/interview")
    public Map<String, Object> interview(
            @RequestBody Map<String, String> body, HttpServletRequest request) {

        String role = body.getOrDefault("role", "Full Stack Developer");
        String answer = body.getOrDefault("answer", "");

        CareerGoal g = goalFor(request);

        String prompt =
                "Act as an India-focused recruiter and interview coach. "
                + "Candidate current role: " + g.getCurrentRole()
                + ", target role: " + role
                + ", experience: " + g.getExperience()
                + ", skills: " + g.getSkills()
                + ", preferred location: " + g.getLocation()
                + ". Ask questions relevant to this profile and current common "
                + "hiring expectations. Candidate answer to evaluate: " + answer
                + ". Give structured feedback on clarity, technical accuracy "
                + "and missing detail. Do not claim objective scoring certainty.";

        String result = ai.generate(
                prompt,
                "Practice topics: REST API design, SQL joins and indexing, "
                + "React state, error handling, testing and deployment. "
                + "Explain one project using problem, design, trade-offs and outcome."
        );

        return Map.of(
                "result", result,
                "aiPowered", ai.isConfigured()
        );
    }

    @PostMapping("/learning-path")
    public Map<String, Object> learningPath(@RequestBody Map<String, String> body) {
        String currentRole = body.getOrDefault("currentRole", "Software Developer");
        String targetRole = body.getOrDefault("targetRole", "Full Stack Developer");
        String experience = body.getOrDefault("experience", "1-3 years");
        String skills = body.getOrDefault("skills", "JavaScript, React, HTML, CSS");
        String location = body.getOrDefault("location", "India");
        String salaryRange = body.getOrDefault("salaryRange", "Not specified");
        String resumeText = body.getOrDefault("resumeText", "").trim();
        String resumeContext = resumeText.isBlank()
                ? "No resume has been uploaded. Use only the candidate's explicitly listed profile skills. Do not assume resume experience."
                : "LATEST ACTIVE RESUME (this is the only resume to use; ignore any earlier resume or role context):\n"
                  + resumeText.substring(0, Math.min(resumeText.length(), 12000));

        String prompt = "You are an India-focused career mentor. Create a personalized learning roadmap using the candidate's latest active resume and current saved career goal. "
                + "Current role: " + currentRole + ". Target role: " + targetRole
                + ". Experience: " + experience + ". Profile skills: " + skills
                + ". Preferred location: " + location + ". Expected annual salary (INR): " + salaryRange + ".\n"
                + resumeContext + "\n"
                + "IMPORTANT: Treat the resume and target career goal as separate facts. Extract education, work history, projects, tools and skills only from the latest active resume supplied above. "
                + "Do not merge, infer, or mention a previous resume, previous target role, or skills absent from this resume. "
                + "Compare the actual resume evidence with the current target role. If the resume is from a different field (for example chemistry while the target is software), clearly explain transferable skills and the genuine domain/technical gaps without pretending the candidate has software experience. "
                + "Do not let the profile skills list override contradictory resume evidence; identify any discrepancy explicitly. Do not invent qualifications or experience. "
                + "Return these sections: RESUME SNAPSHOT; PROFILE FIT; TRANSFERABLE SKILLS; PRIORITY SKILL GAPS; 12-WEEK LEARNING PLAN with weekly deliverables; PORTFOLIO OR PRACTICAL PROJECT; INTERVIEW PREPARATION; FREE LEARNING RESOURCES with reputable URLs. "
                + "Keep the plan realistic for the stated experience and target role. Do not invent market statistics, salaries, or guaranteed outcomes.";

        String fallback = "PERSONALIZED ROADMAP UNAVAILABLE\n\n"
                + "The AI provider did not return a roadmap. Your latest resume has been extracted, but an AI-generated comparison with your current career goal is not available. Try again when the AI service is available.";

        String recommendations = ai.generate(prompt, fallback);
        boolean aiPowered = ai.isConfigured()
                && !recommendations.startsWith("AI request failed:")
                && !recommendations.startsWith("PERSONALIZED ROADMAP UNAVAILABLE");
        return Map.of(
                "recommendations", recommendations,
                "aiPowered", aiPowered,
                "resumeUsed", !resumeText.isBlank(),
                "targetRole", targetRole,
                "currentRole", currentRole
        );
    }

    @GetMapping("/jobs")
    public List<Map<String, Object>> jobs(
            @RequestParam(defaultValue = "India") String location,
            @RequestParam(defaultValue = "software developer") String role) {
        return market.jobs(location, role);
    }

    @GetMapping("/news")
    public List<Map<String, Object>> news() {
        return market.news();
    }

    @GetMapping("/plans")
    public List<Map<String, Object>> plans() {
        return plansData();
    }

    private List<Map<String, Object>> plansData() {
        return List.of(
                Map.of(
                        "name", "Free",
                        "price", "₹0",
                        "features", List.of(
                                "2 resume analyses",
                                "Basic job matching",
                                "Career goal dashboard"
                        )
                ),
                Map.of(
                        "name", "Pro",
                        "price", "₹799/month",
                        "features", List.of(
                                "More resume analyses",
                                "Advanced job matching",
                                "Interview preparation"
                        )
                ),
                Map.of(
                        "name", "Premium",
                        "price", "₹1,499/month",
                        "features", List.of(
                                "All Pro features",
                                "Career assistant",
                                "Advanced learning roadmap"
                        )
                )
        );
    }
}
