package com.example.infina;

import android.support.annotation.NonNull;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnitContent;

import java.util.List;

/**
 * RecyclerView adapter for rendering a horizontal carousel of CleverTap Native Display unit content items.
 * Each item shows a title, message, and media image loaded via Glide.
 * Tapping any item fires a CleverTap display unit click event for the given unit ID.
 */
public class CarouselAdapter extends RecyclerView.Adapter<CarouselAdapter.CarouselViewHolder> {

    private final List<CleverTapDisplayUnitContent> contents;
    private final String unitId;

    /**
     * @param contents list of content items to render in the carousel
     * @param unitId   the CleverTap display unit ID used when firing click events
     */
    public CarouselAdapter(List<CleverTapDisplayUnitContent> contents, String unitId) {
        this.contents = contents;
        this.unitId = unitId;
    }

    @NonNull
    @Override
    public CarouselViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.native_display_card, parent, false);
        return new CarouselViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CarouselViewHolder holder, int position) {
        CleverTapDisplayUnitContent content = contents.get(position);

        holder.title.setText(content.getTitle());
        holder.message.setText(content.getMessage());
        Glide.with(holder.itemView.getContext()).load(content.getMedia()).into(holder.image);

        holder.itemView.setOnClickListener(v ->
                CleverTapAPI.getDefaultInstance(v.getContext())
                        .pushDisplayUnitClickedEventForID(unitId)
        );
    }

    @Override
    public int getItemCount() {
        return contents.size();
    }

    static class CarouselViewHolder extends RecyclerView.ViewHolder {
        TextView title, message;
        ImageView image;

        public CarouselViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.title);
            message = itemView.findViewById(R.id.message);
            image = itemView.findViewById(R.id.image);
        }
    }
}

