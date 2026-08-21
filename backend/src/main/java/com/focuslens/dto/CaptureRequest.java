package com.focuslens.dto;

import jakarta.validation.constraints.NotBlank;

public class CaptureRequest {

    private String screenshotBase64;

    @NotBlank(message = "URL is required")
    private String url;

    private String title;

    private String timestamp;

    public CaptureRequest() {
    }

    public CaptureRequest(String screenshotBase64, String url, String title, String timestamp) {
        this.screenshotBase64 = screenshotBase64;
        this.url = url;
        this.title = title;
        this.timestamp = timestamp;
    }

    public String getScreenshotBase64() {
        return screenshotBase64;
    }

    public void setScreenshotBase64(String screenshotBase64) {
        this.screenshotBase64 = screenshotBase64;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}
