package com.gaelectronica.vault.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
public class ImageController {

    @Operation(
            summary = "Obtener imagen",
            description = "Descarga una imagen específica del directorio de recursos. Endpoint público."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Imagen encontrada"),
            @ApiResponse(responseCode = "404", description = "Imagen no encontrada")
    })
    @GetMapping(value = "/imagen/{nombre}")
    public ResponseEntity<Resource> getImagen(@PathVariable("nombre") String nombre) {
        try {
            Path normalized = Paths.get(nombre).normalize();
            if (normalized.startsWith("..") || normalized.isAbsolute()) {
                return ResponseEntity.badRequest().build();
            }

            Resource image = new ClassPathResource("static/images/" + normalized.toString());
            if (!image.exists() || !image.isReadable()) {
                return ResponseEntity.notFound().build();
            }

            MediaType mediaType = MediaTypeFactory.getMediaType(nombre)
                    .orElse(MediaType.IMAGE_JPEG);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + nombre + "\"")
                    .contentType(mediaType)
                    .body(image);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @Operation(
            summary = "Listar imágenes disponibles",
            description = "Retorna la lista de nombres de imágenes disponibles. Endpoint público."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de imágenes")
    })
    @GetMapping(value = "/imagenes")
    public ResponseEntity<List<String>> listarImagenes() {
        try {
            Resource imagesDir = new ClassPathResource("static/images/");
            if (!imagesDir.exists()) {
                return ResponseEntity.ok(List.of());
            }

            String[] imageNames = imagesDir.getFile().list((dir, name) -> {
                String lower = name.toLowerCase();
                return lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                       lower.endsWith(".png") || lower.endsWith(".gif") ||
                       lower.endsWith(".webp") || lower.endsWith(".bmp");
            });

            List<String> images = imageNames != null ? Arrays.asList(imageNames) : List.of();
            return ResponseEntity.ok(images.stream().sorted().collect(Collectors.toList()));
        } catch (Exception e) {
            return ResponseEntity.ok(List.of());
        }
    }
}
