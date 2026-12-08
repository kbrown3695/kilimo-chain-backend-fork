package com.kilimochain.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;

public class CreateMarketPriceDTO {

    @NotBlank(message = "Crop name cannot be empty")
    private String cropName;

    @NotBlank(message = "County cannot be empty")
    private String county;

    @NotNull(message = "Price per kg cannot be null")
    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than 0")
    private BigDecimal pricePerKg;

    @NotBlank(message = "Unit cannot be empty")
    private String unit;

    public CreateMarketPriceDTO() {}

    public CreateMarketPriceDTO(String cropName, String county, BigDecimal pricePerKg, String unit) {
        this.cropName = cropName;
        this.county = county;
        this.pricePerKg = pricePerKg;
        this.unit = unit;
    }

    public String getCropName() {
        return cropName;
    }

    public void setCropName(String cropName) {
        this.cropName = cropName;
    }

    public String getCounty() {
        return county;
    }

    public void setCounty(String county) {
        this.county = county;
    }

    public BigDecimal getPricePerKg() {
        return pricePerKg;
    }

    public void setPricePerKg(BigDecimal pricePerKg) {
        this.pricePerKg = pricePerKg;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }
}
