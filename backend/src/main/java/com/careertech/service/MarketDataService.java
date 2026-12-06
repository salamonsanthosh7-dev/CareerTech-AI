package com.careertech.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class MarketDataService {
    private final RestClient client = RestClient.create();

    public List<Map<String,Object>> jobs(String location, String role) {
        String safeRole = (role == null || role.isBlank()) ? "software developer" : role.trim();
        String safeLocation = (location == null || location.isBlank()) ? "India" : location.trim();
        String appId = System.getenv("ADZUNA_APP_ID");
        String appKey = System.getenv("ADZUNA_APP_KEY");
        if (appId == null || appId.isBlank() || appKey == null || appKey.isBlank()) {
            return searchLinks(safeRole, safeLocation);
        }
        try {
            Map<?,?> data = client.get().uri(uri -> uri
                    .scheme("https").host("api.adzuna.com").path("/v1/api/jobs/in/search/1")
                    .queryParam("app_id", appId).queryParam("app_key", appKey)
                    .queryParam("results_per_page", 20).queryParam("what", safeRole)
                    .queryParam("where", safeLocation).queryParam("content-type", "application/json").build())
                    .retrieve().body(Map.class);
            Object raw = data == null ? null : data.get("results");
            if (raw instanceof List<?> list && !list.isEmpty()) {
                return list.stream().filter(x -> x instanceof Map)
                        .map(x -> (Map<String,Object>) x).toList();
            }
        } catch (Exception ignored) {
            // Fall through to clearly-labelled external live-search links.
        }
        return searchLinks(safeRole, safeLocation);
    }

    private List<Map<String,Object>> searchLinks(String role, String location) {
        String q = enc(role), loc = enc(location);
        String city = location.split(",")[0].trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        String slug = role.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        return List.of(
            Map.of("title", role + " — Naukri search", "company_name", "Naukri job search", "location", location,
                    "url", "https://www.naukri.com/" + slug + "-jobs-in-" + city, "isSearchLink", true),
            Map.of("title", role + " — Indeed India search", "company_name", "Indeed India", "location", location,
                    "url", "https://in.indeed.com/jobs?q=" + q + "&l=" + loc, "isSearchLink", true),
            Map.of("title", role + " — LinkedIn search", "company_name", "LinkedIn Jobs", "location", location,
                    "url", "https://www.linkedin.com/jobs/search/?keywords=" + q + "&location=" + loc, "isSearchLink", true),
            Map.of("title", role + " — Google Jobs search", "company_name", "Google Jobs", "location", location,
                    "url", "https://www.google.com/search?q=" + enc(role + " jobs " + location) + "&ibp=htl;jobs", "isSearchLink", true)
        );
    }

    private String enc(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }

    public List<Map<String,Object>> news() {
        return List.of(
            Map.of("title", "AI skills are reshaping software development roles", "source", "CareerTech editorial guide", "summary", "Track practical AI engineering, evaluation and workflow skills alongside core software fundamentals.", "url", "https://www.weforum.org/"),
            Map.of("title", "What to look for in modern job descriptions", "source", "CareerTech editorial guide", "summary", "Compare backend, frontend, cloud and collaboration requirements before choosing your next learning goal.", "url", "https://roadmap.sh/"),
            Map.of("title", "Build evidence of skills through portfolio projects", "source", "CareerTech editorial guide", "summary", "Recruiters can evaluate deployed products, code quality, tests and clear technical explanations.", "url", "https://github.com/")
        );
    }
}
