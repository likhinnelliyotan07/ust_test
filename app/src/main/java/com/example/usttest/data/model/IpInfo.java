package com.example.usttest.data.model;

/**
 * Represents public IP information from ipinfo.io API
 */
public class IpInfo {
    
    private String ip;
    private String hostname;
    private String city;
    private String region;
    private String country;
    private String loc;
    private String org;
    private String postal;
    private String timezone;
    
    public IpInfo() {
        this.ip = "";
        this.hostname = "";
        this.city = "";
        this.region = "";
        this.country = "";
        this.loc = "";
        this.org = "";
        this.postal = "";
        this.timezone = "";
    }
    
    // Getters
    public String getIp() { return ip; }
    public String getHostname() { return hostname; }
    public String getCity() { return city; }
    public String getRegion() { return region; }
    public String getCountry() { return country; }
    public String getLoc() { return loc; }
    public String getOrg() { return org; }
    public String getPostal() { return postal; }
    public String getTimezone() { return timezone; }
    
    // Setters
    public void setIp(String ip) { this.ip = ip; }
    public void setHostname(String hostname) { this.hostname = hostname; }
    public void setCity(String city) { this.city = city; }
    public void setRegion(String region) { this.region = region; }
    public void setCountry(String country) { this.country = country; }
    public void setLoc(String loc) { this.loc = loc; }
    public void setOrg(String org) { this.org = org; }
    public void setPostal(String postal) { this.postal = postal; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    
    /**
     * Parse location coordinates
     */
    public double[] getCoordinates() {
        try {
            String[] parts = loc.split(",");
            if (parts.length == 2) {
                return new double[] {
                    Double.parseDouble(parts[0]),
                    Double.parseDouble(parts[1])
                };
            }
        } catch (Exception e) {
            // Ignore parsing errors
        }
        return null;
    }
    
    /**
     * Extract company name from org field (format: "AS12345 Company Name")
     */
    public String getCompanyName() {
        if (org != null && !org.isEmpty()) {
            String[] parts = org.split(" ", 2);
            if (parts.length > 1) {
                return parts[1];
            }
            return org;
        }
        return "Unknown";
    }
    
    /**
     * Get ISP/Carrier info
     */
    public String getCarrierInfo() {
        return (org != null && !org.isEmpty()) ? org : "Unknown";
    }
}

