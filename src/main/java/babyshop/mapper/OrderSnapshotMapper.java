package babyshop.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import babyshop.dto.variant.VariantSelectedOptionResponse;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderSnapshotMapper {

    private final ObjectMapper objectMapper;

    // ==========================================
    // SERIALIZE OPTIONS
    // ==========================================

    public String serializeOptions(
            List<VariantSelectedOptionResponse> options) {

        if (options == null || options.isEmpty()) {

            return "[]";
        }

        try {

            return objectMapper.writeValueAsString(options);

        } catch (Exception exception) {

            throw new IllegalStateException(
                "Varyant secenekleri kaydedilemedi",
                exception
            );
        }
    }

    // ==========================================
    // DESERIALIZE OPTIONS
    // ==========================================

    public List<VariantSelectedOptionResponse> deserializeOptions(
            String json) {

        if (json == null || json.isBlank()) {

            return List.of();
        }

        try {

            List<VariantSelectedOptionResponse> options =
                    objectMapper.readValue(
                        json,
                        new TypeReference<
                            List<VariantSelectedOptionResponse>
                        >() {}
                    );

            return options == null
                    ? List.of()
                    : options;

        } catch (Exception exception) {

            throw new IllegalStateException(
                "Siparis varyant bilgileri okunamadi",
                exception
            );
        }
    }
}