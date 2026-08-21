package com.focuslens.dto;

import com.focuslens.entity.Category;

public class CategoryStat {

    private Category category;
    private Long count;
    private Integer minutes;

    public CategoryStat() {
    }

    public CategoryStat(Category category, Long count, Integer minutes) {
        this.category = category;
        this.count = count;
        this.minutes = minutes;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public Long getCount() {
        return count;
    }

    public void setCount(Long count) {
        this.count = count;
    }

    public Integer getMinutes() {
        return minutes;
    }

    public void setMinutes(Integer minutes) {
        this.minutes = minutes;
    }
}
