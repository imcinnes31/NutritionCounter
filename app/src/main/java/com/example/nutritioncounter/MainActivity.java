package com.example.nutritioncounter;

import static java.lang.Integer.parseInt;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Filter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.AutoCompleteTextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import org.apache.commons.lang3.ArrayUtils;
import android.widget.ArrayAdapter;

public class MainActivity extends AppCompatActivity {
    private int usableHeight;
    private int usableWidth;

    private TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

    private static final Map<Integer, String[]> criteriaMap;

    private static Integer[] nutrientCodes;

    private static final List<String> dropDownList = new ArrayList<>();

    static {
        Map<Integer, String[]> nutrientCriteria = new LinkedHashMap<>();
        nutrientCriteria.put(208, new String[]{"Calories","",""});
        nutrientCriteria.put(204, new String[]{"Fat","Lipides","g"});
        nutrientCriteria.put(606, new String[]{"Saturated","Saturés","g"});
        nutrientCriteria.put(605, new String[]{"Trans","Trans","g"});
        nutrientCriteria.put(205, new String[]{"Carbohydrate","Glucides","g"});
        nutrientCriteria.put(291, new String[]{"Fibre","Fibres","g"});
        nutrientCriteria.put(269, new String[]{"Sugars","Sucres","g"});
        nutrientCriteria.put(203, new String[]{"Protein","Protéines","g"});
        nutrientCriteria.put(601, new String[]{"Cholesterol","Cholestérol","mg"});
        nutrientCriteria.put(307, new String[]{"Sodium","Sodium","mg"});
        nutrientCriteria.put(306, new String[]{"Potassium","Potassium","mg"});
        nutrientCriteria.put(301, new String[]{"Calcium","Calcium","mg"});
        nutrientCriteria.put(303, new String[]{"Iron","Fer","mg"});

        Map<String, String[]> tempMap = new LinkedHashMap<>();
        tempMap.put("Calories",new String[]{"","","208"});
        tempMap.put("Fat",new String[]{"g","Lipides","204"});
        tempMap.put("Saturated",new String[]{"g","Saturés","606"});
        tempMap.put("Trans",new String[]{"g","Trans","605"});
        tempMap.put("Carbohydrate",new String[]{"g","Glucides","205"});
        tempMap.put("Fibre",new String[]{"g","Fibres","291"});
        tempMap.put("Sugars",new String[]{"g","Sucres","269"});
        tempMap.put("Protein",new String[]{"g","Protéines","203"});
        tempMap.put("Cholesterol",new String[]{"mg","Cholestérol","601"});
        tempMap.put("Sodium",new String[]{"mg","Sodium","307"});
        tempMap.put("Potassium",new String[]{"mg","Potassium","306"});
        tempMap.put("Calcium",new String[]{"mg","Calcium","301"});
        tempMap.put("Iron",new String[]{"mg","Fer","303"});
        criteriaMap = Collections.unmodifiableMap(nutrientCriteria); // Makes the map truly immutable

        nutrientCodes = criteriaMap.keySet().toArray(new Integer[criteriaMap.keySet().size()]);
    }

    ArrayList<String> items=new ArrayList<>();

    String currentSearch = "";

    TextView textview;
    Dialog dialog;

    Context currentContext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        currentContext = this;
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        OnBackPressedCallback onBackPressedCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finishAffinity();
            }
        };
        getOnBackPressedDispatcher().addCallback(this,onBackPressedCallback);

        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(metrics);
        usableHeight = metrics.heightPixels;
        usableWidth = metrics.widthPixels;

        int statusHeight = 0;
        int resourceId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resourceId > 0) {
            statusHeight = getResources().getDimensionPixelSize(resourceId);
        }

        int navHeight = 0;
        int resourceId2 = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
        if (resourceId2 > 0) {
            navHeight = getResources().getDimensionPixelSize(resourceId2);
        }
        usableHeight = usableHeight - (statusHeight + navHeight);

        ApiService apiService = RetrofitClient.getRetrofitInstance().create(ApiService.class);
        Call<List<Food>> callFoods = apiService.getAllFoods();

        callFoods.enqueue(new Callback<List<Food>>() {
            @Override
            public void onResponse(Call<List<Food>> call, Response<List<Food>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Food> allFoods = response.body();
                    ArrayList<Food> foodsArray = new ArrayList<Food>(allFoods);
//                    Map<Integer, String> foodsMap = allFoods.stream()
//                            .collect(Collectors.toMap(Food::getFoodCode, Food::getFoodDesc));

//                    Integer[] nutrientNumbers = criteriaMap.values().stream()
//                            .map(valueArray -> parseInt(valueArray[2]))
//                            .toArray(Integer[]::new);

//                    int iterations = 0;
//                    for (Map.Entry<Integer, String> entry : foodsMap.entrySet()) {
//                        if (iterations >= 10) {
//                            break; // Stop after 10 iterations
//                        }
//                        dropDownList.add(entry.getValue());
//                        iterations++;
//                    }

//                    final List<String> allItems = new ArrayList<>(foodsMap.values()); // master list (never mutate)

                    textview=findViewById(R.id.searchableView);
                    foodsArray.sort(Comparator.comparing(Food::getFoodCode));

                    textview.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            // Initialize dialog
                            dialog=new Dialog(MainActivity.this);

                            // set custom dialog
                            dialog.setContentView(R.layout.dialog_searchable_spinner);

                            // set custom height and width
                            dialog.getWindow().setLayout(usableWidth / 5 * 4,usableHeight / 5 * 4);

                            // set transparent background
                            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

                            // show dialog
                            dialog.show();

                            // Initialize and assign variable
                            EditText editText=dialog.findViewById(R.id.edit_text);
                            ListView listView=dialog.findViewById(R.id.list_view);

                            ArrayList<Food> displayFoods = new ArrayList<Food>(foodsArray);
                            displayFoods.sort(Comparator.comparing(Food::getFoodCode));

                            FoodAdapter foodAdapter = new FoodAdapter(MainActivity.this,displayFoods);
                            foodAdapter.clear();
                            foodAdapter.addAll(foodsArray);
                            foodAdapter.notifyDataSetChanged();

                            Button exitButton = dialog.findViewById(R.id.exitButton);
                            exitButton.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    dialog.dismiss();
                                }
                            });

                            // ORIGINAL ADAPTER
                            // Initialize array adapter
//                            List items = new ArrayList<>(allItems);
//                            ArrayAdapter<String> adapter=new ArrayAdapter<>(MainActivity.this, android.R.layout.simple_list_item_1,items)
//                            {
//                                @Override
//                                public Filter getFilter() {
//                                    return new android.widget.Filter() {
//                                        @Override
//                                        protected FilterResults performFiltering(CharSequence constraint) {
//                                            // TODO: go to top of list in dialog
//                                            FilterResults results = new FilterResults();
//                                            List<String> suggestions = new ArrayList<>();
//
//                                            if (constraint == null || constraint.length() == 0) {
//                                                suggestions.addAll(items);
//                                            } else {
//                                                items.clear();
//                                                items.addAll(allItems);
//                                                // TODO: alphabetize the list of items
//                                                Log.d("filter string", constraint.toString());
//                                                Log.d("filter length", String.valueOf(constraint.length()));
//                                                String[] queryWords = constraint.toString().toLowerCase().split(" ");
//                                                for (Iterator<String> iterator = allItems.iterator(); iterator.hasNext();) {
//                                                    String item = iterator.next();
//                                                    String lowerItem = item.toString().toLowerCase();
//                                                    boolean allWordsMatch = true;
//                                                    for (String word : queryWords) {
//                                                        if (!lowerItem.contains(word)) {
//                                                            allWordsMatch = false;
//                                                            break;
//                                                        }
//                                                    }
//                                                    if (allWordsMatch) {
//                                                        suggestions.add(item.toString());
//                                                    }
//                                                }
////                                                for (Object item : items) {
////                                                    String lowerItem = item.toString().toLowerCase();
////                                                    boolean allWordsMatch = true;
////                                                    for (String word : queryWords) {
////                                                        if (!lowerItem.contains(word)) {
////                                                            allWordsMatch = false;
////                                                            break;
////                                                        }
////                                                    }
////                                                    if (allWordsMatch) {
////                                                        suggestions.add(item.toString());
////                                                    }
////                                                }
//                                            }
//                                            results.values = suggestions;
//                                            results.count = suggestions.size();
//                                            return results;
//                                        }
//
//                                        @Override
//                                        protected void publishResults(CharSequence constraint, FilterResults results) {
//                                            clear();
//                                            if (results.count > 0) {
//                                                addAll((List<String>) results.values);
//                                                notifyDataSetChanged();
//                                            }
//                                        }
//                                    };
//                                }
//                            };
//
                            // set adapter
                            listView.setAdapter(foodAdapter);

                            editText.addTextChangedListener(new TextWatcher() {

                                @Override
                                public void beforeTextChanged(CharSequence s, int start, int count, int after) {

                                }

                                @Override
                                public void onTextChanged(CharSequence s, int start, int before, int count) {
                                    foodAdapter.getFilter().filter(s);
                                    listView.setSelection(0);
                                }

                                @Override
                                public void afterTextChanged(Editable s) {

                                }
                            });

                            listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                                @Override
                                public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                                    // when item selected from list
                                    // set selected item on textView
                                    textview.setText(foodAdapter.getItem(position).getFoodDesc());
                                    Log.d("food name", foodAdapter.getItem(position).getFoodDesc());
                                    Log.d("food code", String.valueOf(foodAdapter.getItem(position).getFoodCode()));
                                    int selectedFoodCode = foodAdapter.getItem(position).getFoodCode();

                                    LinearLayout measureSelectionBox = dialog.findViewById(R.id.measureSelectLayout);
                                    LinearLayout searchableSpinnerBox = dialog.findViewById(R.id.searchSpinnerLayout);
                                    LinearLayout measureLayout = dialog.findViewById(R.id.measureContainer);
                                    measureLayout.removeAllViews();
                                    measureSelectionBox.setVisibility(View.VISIBLE);
                                    searchableSpinnerBox.setVisibility(View.GONE);
                                    TextView selectedFoodText = dialog.findViewById(R.id.sampleFoodSelected);
                                    selectedFoodText.setText(foodAdapter.getItem(position).getFoodDesc());
                                    currentSearch = editText.getText().toString();
                                    Button backToSearchButton = dialog.findViewById(R.id.backToSearchButton);
                                    backToSearchButton.setOnClickListener(new View.OnClickListener() {
                                        @Override
                                        public void onClick(View v) {
                                            editText.setText(currentSearch);
                                            foodAdapter.getFilter().filter(currentSearch);
                                            measureSelectionBox.setVisibility(View.GONE);
                                            searchableSpinnerBox.setVisibility(View.VISIBLE);
                                        }
                                    });

                                    Call<List<Servings>> callServings = apiService.getServings(selectedFoodCode);

                                    callServings.enqueue(new Callback<List<Servings>>() {
                                        @Override
                                        public void onResponse(Call<List<Servings>> call, Response<List<Servings>> response) {
                                            if (response.isSuccessful() && response.body() != null) {
                                                List<Servings> allServings = response.body();
                                                ArrayList<Servings> servingsArray = new ArrayList<Servings>(allServings);

                                                for (int i = 0; i < servingsArray.size(); i++) {
                                                    Servings serving = servingsArray.get(i);
                                                    if (!(serving.getMeasureName().equals("no serving specified"))) {
                                                        Button btn = new Button(dialog.getContext());
                                                        btn.setText(serving.getMeasureName());
                                                        btn.setTag(serving);
                                                        btn.setLayoutParams(new LinearLayout.LayoutParams(
                                                                LinearLayout.LayoutParams.MATCH_PARENT,
                                                                LinearLayout.LayoutParams.WRAP_CONTENT));
                                                        btn.setOnClickListener(new View.OnClickListener() {
                                                            @Override
                                                            public void onClick(View v) {
                                                                Servings buttonServingTag = (Servings) btn.getTag();
                                                                Log.d("Current Food", foodAdapter.getItem(position).getFoodDesc());
                                                                Log.d("Button Food", String.valueOf(buttonServingTag.getFoodCode()));
                                                                Log.d("Button Measure", buttonServingTag.getMeasureName());
                                                                Log.d("Button Covert", String.valueOf(buttonServingTag.getConvertFactor()));

                                                                Call<List<Nutrients>> callNutrients = apiService.getNutrients(String.valueOf(buttonServingTag.getFoodCode()));

                                                                callNutrients.enqueue(new Callback<List<Nutrients>>() {
                                                                     @Override
                                                                     public void onResponse(Call<List<Nutrients>> call, Response<List<Nutrients>> response) {
                                                                         if (response.isSuccessful() && response.body() != null) {
                                                                             List<Nutrients> allNutrients = response.body();
                                                                             ArrayList<Nutrients> nutrientsArray = new ArrayList<Nutrients>(allNutrients);
                                                                             Map<Integer, float[]> nutrientsMap = nutrientsArray.stream().collect(
                                                                                     Collectors.toMap(Nutrients::getNutrientCode, Nutrients::getNutrientInfo)
                                                                             );
                                                                             for (Integer code : nutrientCodes) {
                                                                                 Log.d("data code", String.valueOf(code));
                                                                                 if (nutrientsMap.get(code) == null) {
                                                                                     String searchData = criteriaMap.get(code)[0] + " " + "BLANK" + " " + criteriaMap.get(code)[2];
                                                                                     Log.d("data displayed", searchData);
                                                                                 } else {
                                                                                     String searchData = criteriaMap.get(code)[0] + " " + nutrientsMap.get(code)[0] + " " + criteriaMap.get(code)[2];
                                                                                     Log.d("data displayed", searchData);
                                                                                 }
                                                                             }
                                                                         } else {

                                                                         }
                                                                     }

                                                                    @Override
                                                                    public void onFailure(Call<List<Nutrients>> call, Throwable t) {
                                                                        // Handle network errors (e.g., no internet connection)
                                                                        t.printStackTrace();
                                                                    }

                                                                });
                                                                dialog.dismiss();
                                                            }
                                                        });
                                                        measureLayout.addView(btn); // Adds button to the bottom of the container
                                                    }
                                                }
                                            } else {

                                            }
                                        }

                                        @Override
                                        public void onFailure(Call<List<Servings>> call, Throwable t) {
                                            // Handle network errors (e.g., no internet connection)
                                            t.printStackTrace();
                                        }
                                    });
                                    // Dismiss dialog
                                }
                            });
                        }
                    });

                } else {
                    // Handle error responses (e.g., status code 404, 500)
                }
            }

            @Override
            public void onFailure(Call<List<Food>> call, Throwable t) {
                // Handle network errors (e.g., no internet connection)
                t.printStackTrace();
            }
        });

//        dispatchTakePictureIntent();
//        dispatchTakeGalleryIntent();
    }

    static final int REQUEST_IMAGE_CAPTURE = 1;
    static final int REQUEST_IMAGE_GALLERY = 2;
    Uri imageUri; // Store the Uri of the captured image

    public void dispatchTakePictureIntent(View view) {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            // Create a file to save the image
            File photoFile = null;
            try {
                photoFile = createImageFile();
            } catch (IOException ex) {
                // Error occurred while creating the File
            }

            // Continue only if the File was successfully created
            if (photoFile != null) {
                imageUri = FileProvider.getUriForFile(this,
                        "com.example.nutritioncounter.fileprovider",
                        photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, imageUri);
                startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
            }
        }
    }

    private File createImageFile() throws IOException {
        // Create an image file name
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(
                imageFileName,  /* prefix */
                ".jpg",         /* suffix */
                storageDir      /* directory */
        );
        return image;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMAGE_CAPTURE && resultCode == RESULT_OK) {
            // Image is saved to photoUri, now you can process it
            try {
                Bitmap imageBitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), imageUri);
                // Now you have the high-resolution imageBitmap
                // Proceed with text recognition

                InputImage image = InputImage.fromBitmap(imageBitmap, 0); // 0 is rotation degrees

                recognizer.process(image)
                        .addOnSuccessListener(new OnSuccessListener<Text>() {
                            @Override
                            public void onSuccess(Text result) {
                                // Task completed successfull
//                                Set<String> keySet = criteriaMap.keySet();
//                                String[] criteriaStrings = keySet.toArray(new String[0]);

                                String[] nutrientNames = criteriaMap.values().stream()
                                        .map(valueArray -> valueArray[0])
                                        .toArray(String[]::new);

                                StringBuilder chartText = new StringBuilder();
                                StringBuilder testText = new StringBuilder();
                                String recognizedText = result.getText();

                                String[] extractedSplit = recognizedText.split("\\r?\\n|\\r");

                                boolean isSplitChart = false;

                                String[] quantityStrings = {
                                        "cup",
                                        "cups",
                                        "can",
                                        "bottle",
                                        "tsp",
                                        "tbsp",
                                        "portion",
                                        "pouch",
                                        "bowl",
                                        "package",
                                        "bar",
                                };

                                outer:
                                for (int v = 0; v < quantityStrings.length; v++) {
                                    for (int w = 0; w < extractedSplit.length; w++) {
                                        String quantitySearch = " " + quantityStrings[v];
                                        if (extractedSplit[w].contains(quantitySearch) && w + 1 < extractedSplit.length && extractedSplit[w + 1].contains(quantitySearch)) {
                                            isSplitChart = true;
                                            break outer;
                                        }
                                    }
                                }

                                if (isSplitChart == true) {
                                    chartText.append("Yes Split Chart").append("\n\n");
                                    List<String> amountArray = new ArrayList<String>();
                                    String currentCriteria = "";
                                    String lastCriteria = "";

                                    for (int v = 0; v < extractedSplit.length; v++) {
                                        if (!extractedSplit[v].contains("%")) {
                                            outer:
                                            for (int w = 0; w < nutrientNames.length; w++) {
                                                int criteriaLength = nutrientNames[w].length();
                                                for (int x = 0; x < criteriaLength - 2; x++) {
                                                    int searchLength = criteriaLength - x;
                                                    for (int y = 0; y <= criteriaLength - searchLength; y++) {
                                                        if (extractedSplit[v].split(" ")[0].contains(nutrientNames[w].substring(y,y + searchLength))) {
                                                            List<String> newCriteriaArray = new ArrayList<String>(Arrays.asList(nutrientNames));
                                                            currentCriteria = nutrientNames[w];
                                                            newCriteriaArray.remove(nutrientNames[w]);
                                                            nutrientNames = newCriteriaArray.toArray(new String[0]);

                                                            if (amountArray.size() == 1) {
                                                                lastCriteria = currentCriteria;
                                                            } else if (amountArray.size() == 2) {
                                                                chartText.append(currentCriteria).append(" ").append(amountArray.get(1)).append(criteriaMap.get(currentCriteria)[2]).append("\r\n");
                                                                amountArray.remove(1);
                                                                amountArray.remove(0);
                                                            } else if (amountArray.size() > 2 && amountArray.size() <= 5) {
                                                                if (!lastCriteria.isEmpty()) {
                                                                    chartText.append(lastCriteria).append(" ").append(amountArray.get(2)).append(criteriaMap.get(lastCriteria)[2]).append("\r\n");
                                                                    StringBuilder append = chartText.append(currentCriteria).append(" ").append(amountArray.get(3)).append(criteriaMap.get(currentCriteria)[2]).append("\r\n");
                                                                    amountArray.remove(3);
                                                                    amountArray.remove(2);
                                                                    amountArray.remove(1);
                                                                    amountArray.remove(0);
                                                                    lastCriteria = "";
                                                                } else {
                                                                    chartText.append(currentCriteria).append(" ").append(amountArray.get(2)).append(criteriaMap.get(currentCriteria)).append("\r\n");
                                                                    amountArray.remove(2);
                                                                    amountArray.remove(0);
                                                                }
                                                            } else if (amountArray.size() > 5) {
                                                                if (!lastCriteria.isEmpty()) {
                                                                    chartText.append(lastCriteria).append(" ").append(amountArray.get(3)).append(criteriaMap.get(lastCriteria)).append("\r\n");
                                                                    amountArray.remove(3);
                                                                    amountArray.remove(0);
                                                                    chartText.append(currentCriteria).append(" ").append(amountArray.get(2)).append(criteriaMap.get(currentCriteria)).append("\r\n");
                                                                    amountArray.remove(2);
                                                                    amountArray.remove(0);
                                                                    lastCriteria = "";
                                                                } else {
                                                                    chartText.append(currentCriteria).append(" ").append(amountArray.get(3)).append(criteriaMap.get(currentCriteria)).append("\r\n");
                                                                    amountArray.remove(3);
                                                                    amountArray.remove(0);
                                                                }
                                                            }
                                                            break outer;
                                                        }
                                                    }
                                                }
                                            }
                                            String checkString = extractedSplit[v].replace("mg","").replace("g","").replace(" 9","").trim();
                                            if (isNumeric(checkString)) {
                                                amountArray.add(checkString + " ");
                                            }
                                        }
                                    }
                                } else {
                                    boolean criteriaFound;
                                    chartText.append("Not Split Chart").append("\n\n");
                                    for (int w = 0; w < nutrientNames.length; w++) {
                                        int criteriaLength = nutrientNames[w].length();
                                        int maximumSearchLength = criteriaLength / 2;
                                        criteriaFound = false;
                                        outer:
                                        for (int x = 0; x < criteriaLength - maximumSearchLength; x++) {
                                            int searchLength = criteriaLength - x;
                                            for (int y = 0; y <= criteriaLength - searchLength; y++) {
                                                for (int v = 0; v < extractedSplit.length; v++) {
                                                    if (extractedSplit[v].contains(nutrientNames[w].substring(y,y + searchLength))) {
                                                        criteriaFound = true;
                                                        boolean numericFound = false;
//                                                        Log.d("Match", "Found " + criteriaStrings[w] + " in " + extractedSplit[v]);
                                                        testText.append(nutrientNames[w]).append(" found in ").append(extractedSplit[v]).append("\r\n");
                                                        numberFindLoop:
                                                        for (int k = v; k <= v + 3; k++) {
                                                            if (k < extractedSplit.length) {
                                                                String[] lineWords = extractedSplit[k].split(" ");
                                                                for (int z = 0; z < lineWords.length; z++) {
                                                                    String fixedLine = lineWords[z].replace(criteriaMap.get(nutrientCodes[w])[2],"").replace(criteriaMap.get(nutrientCodes[w])[1],"");
                                                                    if (fixedLine.trim().equals("O")) {
                                                                        fixedLine = "0";
                                                                    }
                                                                    if (isNumeric(fixedLine)) {
                                                                        numericFound = true;
                                                                        testText.append("Amount is ").append(fixedLine).append("\r\n");
                                                                        chartText.append(nutrientNames[w]).append(" ").append(fixedLine).append(" ").append(criteriaMap.get(nutrientCodes[w])[2]).append("\r\n");
                                                                        break numberFindLoop;
                                                                    }
                                                                }

                                                            } else {
                                                                break;
                                                            }
                                                        }
                                                        if (!numericFound) {
                                                            chartText.append(nutrientNames[w]).append(" ").append("BLANK").append(" ").append(criteriaMap.get(nutrientCodes[w])[2]).append("\r\n");
                                                            testText.append("Amount not found in ").append(extractedSplit[v]).append(v + 1 < extractedSplit.length ? "," + extractedSplit[v + 1] : "").append(v + 2 < extractedSplit.length ? "," + extractedSplit[v + 2] : "").append(v + 3 < extractedSplit.length ? "," + extractedSplit[v + 3] : "").append(". Next line is: ").append(v + 4 < extractedSplit.length ? extractedSplit[v + 4] : " NONE").append("\r\n");
                                                        }
                                                        break outer;
                                                    }
                                                }
                                            }
                                        }
                                        if (criteriaFound == false) {
                                            chartText.append(nutrientNames[w]).append(" ").append("BLANK").append(" ").append(criteriaMap.get(nutrientCodes[w])[2]).append("\r\n");
                                        }
                                    }

                                }

                                TextView screenText = findViewById(R.id.screenText);
                                chartText.append("\n\n").append(testText);
                                chartText.append("\n\n").append(recognizedText);
                                String chartTextConverted = chartText.toString();
                                screenText.setText(chartTextConverted);
                            }
                        })
                        .addOnFailureListener(
                                new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        // Task failed with an exception

                                        // Handle the error
                                    }
                                });

                getContentResolver().delete(imageUri, null, null);
            } catch (IOException e) {
                // give error message
            }
        } else if (requestCode == REQUEST_IMAGE_GALLERY && resultCode == RESULT_OK) {
            // Image is saved to photoUri, now you can process it
            try {
                Uri selectedImage = data.getData();

                Bitmap imageBitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), selectedImage);

                InputImage image = InputImage.fromBitmap(imageBitmap, 0); // 0 is rotation degrees

                recognizer.process(image)
                        .addOnSuccessListener(new OnSuccessListener<Text>() {
                            @Override
                            public void onSuccess(Text result) {
                                // Task completed successfully
                                String recognizedText = result.getText();
//                                Log.d("extracted text", recognizedText);
                            }
                        })
                        .addOnFailureListener(
                                new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        // Task failed with an exception
                                        // Handle the error
                                    }
                                });

            } catch (IOException e) {
                // give error message
            }
        }
    }

    private static boolean isNumeric(String str) {
        try {
            Double.parseDouble(str);
            return true;
        } catch(NumberFormatException e){
            return false;
        }
    }

//    static final int REQUEST_IMAGE_CAPTURE = 1;
//
//    private void dispatchTakePictureIntent() {
//        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
//        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
//            startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
//        }
//    }
//
//    private void getCamera() {
//
//    }
//
//    private void getGallery() {
//        Intent pickPhoto = new Intent(Intent.ACTION_PICK,
//                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
//        startActivityForResult(pickPhoto , 1);
//    }
//
//    @Override
//    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
//        super.onActivityResult(requestCode, resultCode, data);
//        if (requestCode == REQUEST_IMAGE_CAPTURE && resultCode == RESULT_OK) {
//            Bundle extras = data.getExtras();
//            Bitmap imageBitmap = (Bitmap) extras.get("data");
//
//            InputImage image = InputImage.fromBitmap(imageBitmap, 0);
//
//            recognizer.process(image)
//                    .addOnSuccessListener(visionText -> {
//                        // Task completed successfully
//                        String extractedText = visionText.getText();
//                        // You can also iterate through blocks, lines, and elements
//                        for (Text.TextBlock block : visionText.getTextBlocks()) {
//                            String blockText = block.getText();
//                        }
//                    })
//                    .addOnFailureListener(e -> {
//                        // Handle the error appropriately
//                    });
//        }
//    }

//    @Override
//    protected void onActivityResult(int requestCode, int resultCode, Intent imageReturnedIntent) {
//        super.onActivityResult(requestCode, resultCode, imageReturnedIntent);
//        switch(requestCode) {
//            case 0:
//                if(resultCode == RESULT_OK){
//                    Uri selectedImage = imageReturnedIntent.getData();
//                    Log.d("did it do it?", "camera");
//                    Log.d("camera uri", String.valueOf(selectedImage));
////                    ContentResolver contentResolver = getContentResolver();
////                    Bitmap bitmap = getBitmapFromUriStream(contentResolver, selectedImage);
////
////                    if (bitmap != null) {
////                        Log.d("did it do it?", "got it from camera!");
////                    }
//                }
//                break;
//            case 1:
//                if(resultCode == RESULT_OK){
//                    Uri selectedImage = imageReturnedIntent.getData();
//                    Log.d("did it do it?", "gallery");
//                    ContentResolver contentResolver = getContentResolver();
//                    Bitmap bitmap = getBitmapFromUriStream(contentResolver, selectedImage);
//
//                    if (bitmap != null) {
//                        Log.d("did it do it?", "got it from gallery!");
//                    }
//                }
//                break;
//        }
//    }

//    private static Bitmap getBitmapFromUriStream(ContentResolver contentResolver, Uri imageUri) {
//        InputStream inputStream = null;
//        try {
//            inputStream = contentResolver.openInputStream(imageUri);
//            return BitmapFactory.decodeStream(inputStream);
//        } catch (IOException e) {
//            // give error message here using toast
//            return null;
//        } finally {
//            if (inputStream != null) {
//                try {
//                    inputStream.close();
//                } catch (IOException e) {
//                    // give error message here using toast
//                }
//            }
//        }
//    }
}


