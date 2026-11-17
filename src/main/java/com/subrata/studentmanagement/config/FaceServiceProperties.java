package com.subrata.studentmanagement.config;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
@Component
@ConfigurationProperties(prefix = "app.face")
public class FaceServiceProperties {
    private String serviceBaseUrl = "http://127.0.0.1:5001";
    private String serviceSecret = "";
    private String encryptionKeyBase64 = "";
    private int connectTimeoutSeconds = 3;
    private int requestTimeoutSeconds = 15;
    public String getServiceBaseUrl() {
        return serviceBaseUrl;
    }
    public void setServiceBaseUrl(String serviceBaseUrl) {
        this.serviceBaseUrl = serviceBaseUrl;
    }
    public String getServiceSecret() {
        return serviceSecret;
    }
    public void setServiceSecret(String serviceSecret) {
        this.serviceSecret = serviceSecret;
    }
    public String getEncryptionKeyBase64() {
        return encryptionKeyBase64;
    }
    public void setEncryptionKeyBase64(String encryptionKeyBase64) {
        this.encryptionKeyBase64 = encryptionKeyBase64;
    }

    public int getConnectTimeoutSeconds() {
        return connectTimeoutSeconds;
    }
    public void setConnectTimeoutSeconds(int connectTimeoutSeconds) {
        this.connectTimeoutSeconds = connectTimeoutSeconds;
    }
    public int getRequestTimeoutSeconds() {
        return requestTimeoutSeconds;
    }
    public void setRequestTimeoutSeconds(int requestTimeoutSeconds) {
        this.requestTimeoutSeconds = requestTimeoutSeconds;
    }
}