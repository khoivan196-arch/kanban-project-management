package com.kanban.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class LabelRequest {

    @NotBlank(message = "Tên nhãn không được để trống")
    @Size(max = 50, message = "Tên nhãn tối đa 50 ký tự")
    private String name;

    @NotBlank(message = "Màu sắc không được để trống")
    @Pattern(
        regexp = "^#[0-9a-fA-F]{6}$",
        message = "Mã màu không hợp lệ"
    )
    private String color;

    public LabelRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }
}