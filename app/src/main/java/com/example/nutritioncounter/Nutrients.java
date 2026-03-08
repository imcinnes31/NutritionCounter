package com.example.nutritioncounter;

import com.google.gson.annotations.SerializedName;

import java.util.Map;

public class Nutrients {
    @SerializedName("nutrient_name_id")
    private int nutrientCode;
    @SerializedName("nutrient_value")
    private float value;
    @SerializedName("standard_error")
    private float error;

    public int getNutrientCode() { return nutrientCode; }
    public float[] getNutrientInfo() {
        return new float[]{value, error};
    }

}
