package com.focuslens.controller;

import com.focuslens.entity.Screenshot;
import com.focuslens.exception.ResourceNotFoundException;
import com.focuslens.repository.ScreenshotRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/screenshots")
public class ScreenshotController {

    private final ScreenshotRepository screenshotRepository;

    public ScreenshotController(ScreenshotRepository screenshotRepository) {
        this.screenshotRepository = screenshotRepository;
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> getScreenshot(@PathVariable Long id) {
        Screenshot screenshot = screenshotRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Screenshot not found with id: " + id));

        if (screenshot.getImageData() == null || screenshot.getImageData().length == 0) {
            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_JPEG);
        headers.setContentLength(screenshot.getImageData().length);
        headers.setCacheControl("public, max-age=86400");

        return new ResponseEntity<>(screenshot.getImageData(), headers, HttpStatus.OK);
    }
}
