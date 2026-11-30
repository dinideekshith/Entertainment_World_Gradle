package in.sp.main.service;

import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared JSON parser/serializer for CastingCompany movies, reels, and portfolio photo lists.
 */
@Service
public class CastingMediaJsonHelper {

    private static final TypeReference<List<Map<String, Object>>> VIDEO_LIST_TYPE = new TypeReference<>() {};
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {};

    private final ObjectMapper objectMapper;

    public CastingMediaJsonHelper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> parseVideos(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            List<Map<String, Object>> raw = objectMapper.readValue(json, VIDEO_LIST_TYPE);
            if (raw == null) return new ArrayList<>();
            List<Map<String, Object>> normalized = new ArrayList<>();
            for (int i = 0; i < raw.size(); i++) {
                Map<String, Object> item = raw.get(i);
                if (item == null) continue;
                Map<String, Object> copy = new LinkedHashMap<>(item);
                copy.putIfAbsent("id", "idx-" + i);
                copy.putIfAbsent("category", "Showreel");
                normalized.add(copy);
            }
            return normalized;
        } catch (RuntimeException ex) {
            return new ArrayList<>();
        }
    }

    public String toJson(List<Map<String, Object>> items) {
        return objectMapper.writeValueAsString(items == null ? List.of() : items);
    }

    public List<String> parsePhotos(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            List<String> raw = objectMapper.readValue(json, STRING_LIST_TYPE);
            if (raw == null) return new ArrayList<>();
            return raw.stream()
                    .filter(s -> s != null && !s.isBlank())
                    .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        } catch (RuntimeException ex) {
            return new ArrayList<>();
        }
    }

    public String toPhotosJson(List<String> photos) {
        List<String> clean = photos == null ? List.of() : photos.stream()
                .filter(s -> s != null && !s.isBlank())
                .distinct()
                .toList();
        return objectMapper.writeValueAsString(clean);
    }
}
