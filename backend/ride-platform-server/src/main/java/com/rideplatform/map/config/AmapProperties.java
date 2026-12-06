package com.rideplatform.map.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "amap")
public class AmapProperties {

    private String webKey;
    private String webSecurityCode;
    private String serviceKey;

    public String getWebKey() {
        return webKey;
    }

    public void setWebKey(String webKey) {
        this.webKey = webKey;
    }

    public String getWebSecurityCode() {
        return webSecurityCode;
    }

    public void setWebSecurityCode(String webSecurityCode) {
        this.webSecurityCode = webSecurityCode;
    }

    public String getServiceKey() {
        return serviceKey;
    }

    public void setServiceKey(String serviceKey) {
        this.serviceKey = serviceKey;
    }
}

