package ru.superplushkin.sushishop.models;

@lombok.Getter
@lombok.Setter
@lombok.AllArgsConstructor
public class Category {
    private String id;
    private String name;
    private int iconResource;
}