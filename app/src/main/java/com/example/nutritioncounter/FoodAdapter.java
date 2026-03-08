package com.example.nutritioncounter;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Iterator;

public class FoodAdapter extends ArrayAdapter<Food> {
    private ArrayList<Food> originalItems;
    private ArrayList<Food> filteredItems;

    public FoodAdapter(Context context, ArrayList<Food> items) {
        super(context, 0 , items);
        this.originalItems = new ArrayList<>(items);
        this.filteredItems = new ArrayList<>(items);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Food item = getItem(position);
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(android.R.layout.simple_list_item_1, parent, false);
        }
        TextView tv = convertView.findViewById(android.R.id.text1);
        tv.setText(item.getFoodDesc());

        convertView.setTag(item.getFoodCode());
        return convertView;
    }

    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                FilterResults results = new FilterResults();
                ArrayList<Food> suggestions = new ArrayList<>();

                if (constraint == null || constraint.length() == 0) {
                    suggestions.addAll(originalItems);
                } else {
//                    filteredItems.clear();
//                    filteredItems.addAll(originalItems);
                    // TODO: alphabetize the list of items
//                    Log.d("filter string", constraint.toString());
//                    Log.d("filter length", String.valueOf(constraint.length()));
                    String[] queryWords = constraint.toString().toLowerCase().split(" ");
                    for (Iterator<Food> iterator = originalItems.iterator(); iterator.hasNext();) {
                        Food item = iterator.next();
                        String lowerItem = item.getFoodDesc().toLowerCase();
                        boolean allWordsMatch = true;
                        for (String word : queryWords) {
                            if (!lowerItem.contains(word)) {
                                allWordsMatch = false;
                                break;
                            }
                        }
                        if (allWordsMatch) {
                            suggestions.add(item);
                        }
                    }
                }

                results.values = suggestions;
                results.count = suggestions.size();
                return results;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                clear();
                if (results.count > 0) {
                    addAll((ArrayList<Food>) results.values);
                    notifyDataSetChanged();
                }
            }
        };
    }
}
