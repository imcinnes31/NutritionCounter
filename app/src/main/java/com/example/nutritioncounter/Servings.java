package com.example.nutritioncounter;

import com.google.gson.annotations.SerializedName;

public class Servings {

    @SerializedName("food_code")
    private int foodCode;

    @SerializedName("measure_name")
    private String measureName;

    @SerializedName("conversion_factor_value")
    private float convertFactor;

    public int getFoodCode() { return foodCode; }
    public String getMeasureName() { return measureName; }
    public float getConvertFactor() { return convertFactor; }
}
