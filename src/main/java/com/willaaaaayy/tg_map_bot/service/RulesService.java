package com.willaaaaayy.tg_map_bot.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class RulesService {
    private Map<String, Object> aliases = new HashMap<>();
    private List<Map<String, Object>> patterns = List.of();

    @PostConstruct
    public void loadRules() {
        try {
            ClassPathResource resource = new ClassPathResource("rules.json");
            if (resource.exists()) {
                ObjectMapper mapper = new ObjectMapper();
                Map<String, Object> rules = mapper.readValue(resource.getInputStream(), 
                    new TypeReference<Map<String, Object>>() {});
                
                @SuppressWarnings("unchecked")
                Map<String, Object> aliasesMap = (Map<String, Object>) rules.get("aliases");
                if (aliasesMap != null) {
                    this.aliases = aliasesMap;
                }
                
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> patternsList = (List<Map<String, Object>>) rules.get("patterns");
                if (patternsList != null) {
                    this.patterns = patternsList;
                }
                
                log.info("Loaded {} aliases and {} patterns", aliases.size(), patterns.size());
            } else {
                log.warn("rules.json not found, using empty rules");
            }
        } catch (IOException e) {
            log.error("Error loading rules.json", e);
        }
    }

    public Map<String, Object> getAliases() {
        return aliases;
    }

    public List<Map<String, Object>> getPatterns() {
        return patterns;
    }
}

