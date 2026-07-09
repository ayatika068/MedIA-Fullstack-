package com.MedIA.backend.services.external;

import com.MedIA.backend.dto.ImageAnalysisResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class MedicalImageAiClient {

    private final RestTemplate restTemplate;

    public MedicalImageAiClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(10_000);
        requestFactory.setReadTimeout(180_000);
        this.restTemplate = new RestTemplate(requestFactory);
    }

    @Value("${medical.ai.service-url:http://localhost:8001/predict}")
    private String aiServiceUrl;

    public ImageAnalysisResult analyser(MultipartFile image, String typeImage) {
        try {
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("type_image", typeImage);
            body.add("file", toResource(image));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            ResponseEntity<ImageAnalysisResult> response = restTemplate.postForEntity(
                aiServiceUrl,
                new HttpEntity<>(body, headers),
                ImageAnalysisResult.class
            );

            return response.getBody();
        } catch (IOException | RestClientException ex) {
            return fallbackResult(typeImage);
        }
    }

    private ByteArrayResource toResource(MultipartFile image) throws IOException {
        return new ByteArrayResource(image.getBytes()) {
            @Override
            public String getFilename() {
                return image.getOriginalFilename();
            }
        };
    }

    private ImageAnalysisResult fallbackResult(String typeImage) {
        return new ImageAnalysisResult(
            typeImage,
            "service-ia-indisponible",
            "Analyse IA indisponible",
            0.0,
            List.of(
                "Le service IA Python ne repond pas dans le delai attendu.",
                "Au premier appel, TorchXRayVision peut telecharger ou charger les poids du modele."
            ),
            "Verifier le terminal Python, attendre la fin du chargement du modele, puis relancer l'analyse."
        );
    }
}
