package in.pishon.shop.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pishon")
public class PishonProperties {

    private String merchantVpa;
    private String merchantName;
    private String ayushLicenceNo;
    private String appBaseUrl;
    private String apiBaseUrl;

    public String getMerchantVpa() { return merchantVpa; }
    public void setMerchantVpa(String v) { this.merchantVpa = v; }
    public String getMerchantName() { return merchantName; }
    public void setMerchantName(String v) { this.merchantName = v; }
    public String getAyushLicenceNo() { return ayushLicenceNo; }
    public void setAyushLicenceNo(String v) { this.ayushLicenceNo = v; }
    public String getAppBaseUrl() { return appBaseUrl; }
    public void setAppBaseUrl(String v) { this.appBaseUrl = v; }
    public String getApiBaseUrl() { return apiBaseUrl; }
    public void setApiBaseUrl(String v) { this.apiBaseUrl = v; }
}
