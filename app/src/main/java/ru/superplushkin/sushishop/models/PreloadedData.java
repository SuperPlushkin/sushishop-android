package ru.superplushkin.sushishop.models;
import android.os.Parcel;
import android.os.Parcelable;

import java.util.ArrayList;
import java.util.List;

@lombok.Getter
@lombok.Setter
public class PreloadedData implements Parcelable {
    private List<Product> products;
    private double totalProducts;
    private boolean hasMore;

    public PreloadedData() {
        this.products = new ArrayList<>();
    }

    protected PreloadedData(Parcel in) {
        products = in.createTypedArrayList(Product.CREATOR);
        totalProducts = in.readDouble();
        hasMore = in.readByte() != 0;
    }

    public static final Creator<PreloadedData> CREATOR = new Creator<>() {
        @Override
        public PreloadedData createFromParcel(Parcel in) {
            return new PreloadedData(in);
        }

        @Override
        public PreloadedData[] newArray(int size) {
            return new PreloadedData[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeTypedList(products);
        dest.writeDouble(totalProducts);
        dest.writeByte((byte) (hasMore ? 1 : 0));
    }
}
