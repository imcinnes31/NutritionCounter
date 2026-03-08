package com.example.nutritioncounter;

import com.google.gson.annotations.SerializedName;

public class Food {
    @SerializedName("food_code")
    private int foodCode;
    @SerializedName("food_description")
    private String foodDesc;

    public int getFoodCode() { return foodCode; }
    public String getFoodDesc() { return foodDesc; }

    @Override
    public String toString() {
        return foodDesc;
    }
}
