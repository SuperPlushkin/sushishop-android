package ru.superplushkin.sushishop.models;

import android.os.Parcel;
import android.os.Parcelable;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Product implements Serializable, Parcelable {
    @SerializedName("id")
    private int id;

    @SerializedName("title")
    private String title;

    @SerializedName("price")
    private double price;

    @SerializedName("imageUrl")
    private String imageUrl;

    @SerializedName("category")
    private String category;

    @SerializedName("description")
    private String description;

    @SerializedName("quantityInfo")
    private String quantityInfo;

    @SerializedName("images")
    private List<String> images;

    @SerializedName("mainImage")
    private String mainImage;

    public String getFormattedPrice() {
        return String.format("%.0f ₽", price);
    }

    protected Product(Parcel in) {
        id = in.readInt();
        title = in.readString();
        price = in.readDouble();
        imageUrl = in.readString();
        category = in.readString();
        description = in.readString();
        images = in.createStringArrayList();
        mainImage = in.readString();
        quantityInfo = in.readString();
    }

    public static final Creator<Product> CREATOR = new Creator<Product>() {
        @Override
        public Product createFromParcel(Parcel in) {
            return new Product(in);
        }

        @Override
        public Product[] newArray(int size) {
            return new Product[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(id);
        dest.writeString(title);
        dest.writeDouble(price);
        dest.writeString(imageUrl);
        dest.writeString(category);
        dest.writeString(description);
        dest.writeStringList(images);
        dest.writeString(mainImage);
        dest.writeString(quantityInfo);
    }
}