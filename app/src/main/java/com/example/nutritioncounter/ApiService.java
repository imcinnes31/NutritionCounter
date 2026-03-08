package com.example.nutritioncounter;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {
    @GET("food/?type=json&lang=en")
    Call<List<Food>> getAllFoods(

    );

    @GET("nutrientamount/?type=json&lang=en")
    Call<List<Nutrients>> getNutrients(
            @Query("id") String foodCode
    );

    @GET("servingsize/?type=json&lang=en")
    Call<List<Servings>> getServings(
            @Query("id") int foodCode
    );
}
