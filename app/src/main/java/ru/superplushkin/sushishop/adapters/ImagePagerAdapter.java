package ru.superplushkin.sushishop.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import ru.superplushkin.sushishop.R;
import java.util.List;

public class ImagePagerAdapter extends RecyclerView.Adapter<ImagePagerAdapter.ViewHolder> {
    private final List<String> images;
    private final IImageLoader imageLoader;

    public ImagePagerAdapter(List<String> images, IImageLoader imageLoader) {
        this.images = images;
        this.imageLoader = imageLoader;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_image, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String imageUrl = images != null && position < images.size() ? images.get(position) : "";
        imageLoader.loadProductImage(holder.imageView, imageUrl);
    }

    @Override
    public int getItemCount() {
        return images != null && !images.isEmpty() ? images.size() : 1;
    }

    public interface IImageLoader {
        void loadProductImage(ImageView imageView, String imageUrl);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        ViewHolder(View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.imageView);
        }
    }
}